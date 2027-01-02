package vn.edu.qnu.furniture.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaUpdate;
import jakarta.persistence.criteria.Root;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.order.Cart;
import org.salespointframework.order.Order;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.FileSystemUtils;

import vn.edu.qnu.furniture.FurnitureApplication;
import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.accounts.AccountForm;
import vn.edu.qnu.furniture.catalog.BusinessStatus;
import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductForm;
import vn.edu.qnu.furniture.catalog.ProductService;
import vn.edu.qnu.furniture.inventory.StockService;
import vn.edu.qnu.furniture.sales.OrderQueryService.OrderDetailView;
import vn.edu.qnu.furniture.sales.OrderQueryService.OrderLineView;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
                "spring.datasource.url=jdbc:h2:mem:test-furniture-orders;DB_CLOSE_DELAY=-1",
                "spring.jpa.hibernate.ddl-auto=create-drop"
})
class OrderQueryServiceTests {

        @Autowired
        private OrderQueryService orderQueryService;

        @Autowired
        private OrderManagement<Order> orderManagement;

        @Autowired
        private SalesService salesService;

        @Autowired
        private CartService cartService;

        @Autowired
        private ProductService productService;

        @Autowired
        private StockService stockService;

        @Autowired
        private AccountService accountService;

        @Autowired
        private EntityManager entityManager;

        @Autowired
        private TransactionTemplate transactionTemplate;

        @Autowired
        private MockMvc mockMvc;

        private UserAccount manager;
        private UserAccount employee1;
        private UserAccount employee2;

        @BeforeEach
        void setUp() {
                // Don sach don hang giua cac bai test de moi TC co bo du lieu doc lap, ro rang
                transactionTemplate.executeWithoutResult(status -> {
                        List<Order> allOrders = orderManagement.findAll(Pageable.unpaged()).getContent();
                        for (Order order : allOrders) {
                                orderManagement.delete(order);
                        }
                });

                manager = accountService.findByUsername("manager").orElseThrow();
                employee1 = accountService.findByUsername("employee").orElseThrow();
                employee2 = accountService.findByUsername("employee2").orElseGet(() -> {
                        AccountForm form = new AccountForm();
                        form.setUsername("employee2");
                        form.setFullName("Trần Thị Thu");
                        form.setEmail("employee2@qnu-furniture.local");
                        form.setPassword("Employee@123");
                        return accountService.createAccount(form);
                });

                // Dam bao ton kho du cho CH-001 va TB-001 trong cac bai test tao don
                FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
                if (productService.getStockQuantity(ch001) < 10) {
                        stockService.importStock(ch001.getId(), 20, "manager");
                }
                FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow();
                if (productService.getStockQuantity(tb001) < 10) {
                        stockService.importStock(tb001.getId(), 20, "manager");
                }
        }

        @Test
        void tc05_01_managerViewsAllOrdersFromAllEmployeesSortedNewestFirst() throws Exception {
                FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
                FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow();

                Order olderOrder = createCompletedOrder(employee1, ch001, 1, LocalDateTime.of(2026, 12, 20, 9, 0));
                Order newerOrder = createCompletedOrder(employee2, tb001, 1, LocalDateTime.of(2026, 12, 28, 15, 30));

                List<Order> managerOrders = orderQueryService.findOrders(manager, null, null);
                assertThat(managerOrders).hasSize(2);
                assertThat(managerOrders.get(0).getId()).isEqualTo(newerOrder.getId());
                assertThat(managerOrders.get(1).getId()).isEqualTo(olderOrder.getId());

                mockMvc.perform(get("/orders/all").with(user("manager").roles("MANAGER")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(2)))
                                .andExpect(content().string(containsString("Trần Thị Thu")))
                                .andExpect(content().string(containsString("Nhân viên Bán hàng")))
                                .andExpect(content().string(containsString("Hoàn tất")));

                mockMvc.perform(get("/orders").with(user("manager").roles("MANAGER")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(2)));
        }

        @Test
        void tc05_02_employeeOnlySeesOwnOrdersOnOrdersList() throws Exception {
                FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
                FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow();

                Order emp1Order = createCompletedOrder(employee1, ch001, 1, LocalDateTime.of(2026, 12, 26, 10, 0));
                Order emp2Order = createCompletedOrder(employee2, tb001, 1, LocalDateTime.of(2026, 12, 27, 11, 0));

                List<Order> emp1Orders = orderQueryService.findOrders(employee1, null, null);
                assertThat(emp1Orders).hasSize(1);
                assertThat(emp1Orders.get(0).getId()).isEqualTo(emp1Order.getId());

                mockMvc.perform(get("/orders").with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(1)))
                                .andExpect(content().string(containsString(emp1Order.getId().toString())))
                                .andExpect(content().string(not(containsString(emp2Order.getId().toString()))));
        }

        @Test
        void tc05_03_employeeBlockedWith403WhenOpeningAnotherEmployeesOrderDirectUrl() throws Exception {
                FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow();
                Order emp2Order = createCompletedOrder(employee2, tb001, 1, LocalDateTime.of(2026, 12, 28, 14, 0));

                // Tang Service nem AccessDeniedException (BR-09, GD-12)
                assertThatThrownBy(() -> orderQueryService.findOrderDetail(emp2Order.getId(), employee1))
                                .isInstanceOf(AccessDeniedException.class);

                // Tang Web tra HTTP 403 Forbidden
                mockMvc.perform(get("/orders/" + emp2Order.getId())
                                .with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().isForbidden());

                // Manager van xem binh thuong
                mockMvc.perform(get("/orders/" + emp2Order.getId())
                                .with(user("manager").roles("MANAGER")))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Trần Thị Thu")));

                // Don hang khong ton tai -> redirect /orders kem flash loi
                mockMvc.perform(get("/orders/00000000-0000-0000-0000-000000000000")
                                .with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().is3xxRedirection())
                                .andExpect(redirectedUrl("/orders"))
                                .andExpect(flash().attribute("errorMessage", "Không tìm thấy đơn hàng."));
        }

        @Test
        void tc05_04_employeeForbidden403OnManagerAllOrdersRoute() throws Exception {
                mockMvc.perform(get("/orders/all").with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().isForbidden());
        }

        @Test
        void tc05_05_orderDetailPreservesSaleSnapshotAfterProductPriceChangeAndDiscontinueBr08() throws Exception {
                // Tao SP rieng de doi gia va ngung kinh doanh sau khi ban ma khong anh huong du
                // lieu mau
                ProductForm newForm = new ProductForm();
                newForm.setProductCode("CH-888");
                newForm.setName("Ghế gỗ óc chó phiên bản gốc");
                newForm.setFurnitureCategory(vn.edu.qnu.furniture.catalog.FurnitureCategory.CHAIR);
                newForm.setPriceVnd(2000000L);
                newForm.setMaterial("Gỗ óc chó");
                newForm.setLengthCm(55);
                newForm.setWidthCm(50);
                newForm.setHeightCm(85);
                newForm.setColor("Nâu trầm");
                newForm.setAssembly(vn.edu.qnu.furniture.catalog.AssemblyType.PRE_ASSEMBLED);

                FurnitureProduct tempProduct = productService.findByProductCode("CH-888")
                                .orElseGet(() -> productService.createProduct(newForm));
                stockService.importStock(tempProduct.getId(), 5, "manager");

                Order order = createCompletedOrder(employee1, tempProduct, 2, LocalDateTime.of(2026, 12, 29, 16, 15));

                // Sau khi ban, Quan ly doi ten, tang gia len 3.500.000 VND va ngung kinh doanh
                // SP
                ProductForm edited = ProductForm.fromProduct(tempProduct);
                edited.setName("Ghế gỗ óc chó phiên bản mới tăng giá");
                edited.setPriceVnd(3500000L);
                productService.updateProduct(tempProduct.getId(), edited);
                productService.changeStatus(tempProduct.getId(), BusinessStatus.DISCONTINUED);

                // Chi tiet don hang cu van phai giu nguyen ten goc & don gia 2.000.000 VND
                // (BR-08)
                OrderDetailView detail = orderQueryService.findOrderDetailView(order.getId(), employee1);
                assertThat(detail.status()).isEqualTo(OrderStatus.COMPLETED);
                assertThat(detail.statusLabel()).isEqualTo("Hoàn tất");
                assertThat(detail.totalAmountVnd()).isEqualTo(4000000L);
                assertThat(detail.lines()).hasSize(1);

                OrderLineView line = detail.lines().get(0);
                assertThat(line.productName()).isEqualTo("Ghế gỗ óc chó phiên bản gốc");
                assertThat(line.unitPriceVnd()).isEqualTo(2000000L);
                assertThat(line.quantity()).isEqualTo(2);
                assertThat(line.lineTotalVnd()).isEqualTo(4000000L);

                mockMvc.perform(get("/orders/" + order.getId()).with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Ghế gỗ óc chó phiên bản gốc")))
                                .andExpect(content().string(containsString("2.000.000 ₫")))
                                .andExpect(content().string(containsString("4.000.000 ₫")))
                                .andExpect(content().string(containsString("Hoàn tất")))
                                .andExpect(content().string(not(containsString("3.500.000 ₫"))));
        }

        @Test
        void tc05_06_filtersOrdersByFullDateRangeInclusiveEx01() throws Exception {
                FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();

                Order dec20 = createCompletedOrder(employee1, ch001, 1, LocalDateTime.of(2026, 12, 20, 8, 30));
                Order dec25 = createCompletedOrder(employee1, ch001, 1, LocalDateTime.of(2026, 12, 25, 12, 0));
                Order dec30 = createCompletedOrder(employee2, ch001, 1, LocalDateTime.of(2026, 12, 30, 23, 45));

                // Loc 2026-12-22 .. 2026-12-28 -> chi con dec25
                mockMvc.perform(get("/orders/all")
                                .param("fromDate", "2026-12-22")
                                .param("toDate", "2026-12-28")
                                .with(user("manager").roles("MANAGER")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(1)))
                                .andExpect(content().string(containsString(dec25.getId().toString())))
                                .andExpect(content().string(not(containsString(dec20.getId().toString()))))
                                .andExpect(content().string(not(containsString(dec30.getId().toString()))));

                // Kiem tra tinh bien inclusive (2026-12-20 .. 2026-12-30 -> du ca 3 don)
                List<Order> boundaryOrders = orderQueryService.findOrders(
                                manager, LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 30));
                assertThat(boundaryOrders).hasSize(3);
        }

        @Test
        void tc05_07_filtersOrdersWithSingleDateBoundRespectingUserRoleEx01() throws Exception {
                FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();

                Order dec20Emp1 = createCompletedOrder(employee1, ch001, 1, LocalDateTime.of(2026, 12, 20, 9, 0));
                Order dec26Emp1 = createCompletedOrder(employee1, ch001, 1, LocalDateTime.of(2026, 12, 26, 14, 0));
                Order dec28Emp2 = createCompletedOrder(employee2, ch001, 1, LocalDateTime.of(2026, 12, 28, 16, 0));

                // Chi nhap fromDate = 2026-12-25 voi MANAGER -> thay dec26Emp1 va dec28Emp2
                mockMvc.perform(get("/orders/all")
                                .param("fromDate", "2026-12-25")
                                .with(user("manager").roles("MANAGER")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(2)))
                                .andExpect(content().string(not(containsString(dec20Emp1.getId().toString()))));

                // Chi nhap fromDate = 2026-12-25 voi EMPLOYEE1 -> chi thay dec26Emp1 (van an
                // dec28Emp2)
                mockMvc.perform(get("/orders")
                                .param("fromDate", "2026-12-25")
                                .with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(1)))
                                .andExpect(content().string(containsString(dec26Emp1.getId().toString())))
                                .andExpect(content().string(not(containsString(dec28Emp2.getId().toString()))));

                // Chi nhap toDate = 2026-12-25 voi MANAGER -> chi thay dec20Emp1
                mockMvc.perform(get("/orders/all")
                                .param("toDate", "2026-12-25")
                                .with(user("manager").roles("MANAGER")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(1)))
                                .andExpect(content().string(containsString(dec20Emp1.getId().toString())));
        }

        @Test
        void tc05_08_rejectsInvalidDateRangeFromAfterToOrMalformedDateEx01() throws Exception {
                assertThatThrownBy(() -> orderQueryService.findOrders(
                                manager, LocalDate.of(2026, 12, 30), LocalDate.of(2026, 12, 20)))
                                .isInstanceOf(IllegalArgumentException.class)
                                .hasMessageContaining("Ngày bắt đầu không được lớn hơn ngày kết thúc");

                mockMvc.perform(get("/orders/all")
                                .param("fromDate", "2026-12-30")
                                .param("toDate", "2026-12-20")
                                .with(user("manager").roles("MANAGER")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(0)))
                                .andExpect(content().string(
                                                containsString("Ngày bắt đầu không được lớn hơn ngày kết thúc.")));

                mockMvc.perform(get("/orders")
                                .param("fromDate", "ngay-sai")
                                .with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("orders", hasSize(0)))
                                .andExpect(content().string(containsString("không đúng định dạng ngày")));
        }

        @Test
        void tc05_09_dashboardsShowLiveStatsReadyBadgesAndCheckoutResultLinksToOrderDetail() throws Exception {
                FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
                createCompletedOrder(employee1, ch001, 1, LocalDateTime.of(2026, 12, 31, 10, 0));

                mockMvc.perform(get("/manager/dashboard").with(user("manager").roles("MANAGER")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("totalOrders", 1L))
                                .andExpect(content().string(not(containsString("Đang phát triển"))))
                                .andExpect(content().string(containsString("/orders/all")));

                mockMvc.perform(get("/employee/dashboard").with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().isOk())
                                .andExpect(model().attribute("myOrdersCount", 1L))
                                .andExpect(content().string(not(containsString("Đang phát triển"))))
                                .andExpect(content().string(containsString("/orders")));

                // Checkout thanh cong tren /checkout/confirm hien nut Xem chi tiet don hang tro
                // ve /orders/{id}
                MockHttpSession session = new MockHttpSession();
                Cart cart = new Cart();
                cartService.addItem(cart, ch001, 1);
                session.setAttribute(CartService.CART_SESSION_KEY, cart);

                mockMvc.perform(post("/checkout/confirm")
                                .session(session)
                                .with(csrf())
                                .with(user("employee").roles("EMPLOYEE")))
                                .andExpect(status().isOk())
                                .andExpect(content().string(containsString("Xem chi tiết đơn hàng")))
                                .andExpect(content().string(containsString("/orders/")));
        }

        @Test
        void tc05_10_ordersPersistAcrossH2FileRestartNfr08() throws Exception {
                Path tempDir = Files.createTempDirectory("furniture-h2-orders-restart-");
                String jdbcUrl = "jdbc:h2:file:"
                                + tempDir.resolve("furniture-db").toAbsolutePath().toString().replace("\\", "/");
                String[] args = {
                                "--spring.main.web-application-type=none",
                                "--spring.datasource.url=" + jdbcUrl,
                                "--spring.jpa.hibernate.ddl-auto=update",
                                "--spring.h2.console.enabled=false"
                };

                try {
                        OrderIdentifier savedOrderId;
                        try (ConfigurableApplicationContext firstRun = SpringApplication.run(FurnitureApplication.class,
                                        args)) {
                                AccountService accSvc = firstRun.getBean(AccountService.class);
                                ProductService prodSvc = firstRun.getBean(ProductService.class);
                                CartService cSvc = firstRun.getBean(CartService.class);
                                SalesService sSvc = firstRun.getBean(SalesService.class);

                                UserAccount emp = accSvc.findByUsername("employee").orElseThrow();
                                FurnitureProduct ch001 = prodSvc.findByProductCode("CH-001").orElseThrow();

                                Cart cart = new Cart();
                                cSvc.addItem(cart, ch001, 2);
                                Order order = sSvc.checkout(cart, emp);
                                savedOrderId = order.getId();
                        }

                        try (ConfigurableApplicationContext secondRun = SpringApplication
                                        .run(FurnitureApplication.class, args)) {
                                AccountService accSvc = secondRun.getBean(AccountService.class);
                                OrderQueryService querySvc = secondRun.getBean(OrderQueryService.class);

                                UserAccount emp = accSvc.findByUsername("employee").orElseThrow();
                                UserAccount mgr = accSvc.findByUsername("manager").orElseThrow();

                                assertThat(querySvc.countAllOrders()).isEqualTo(1L);
                                OrderDetailView detail = querySvc.findOrderDetailView(savedOrderId, emp);
                                assertThat(detail.status()).isEqualTo(OrderStatus.COMPLETED);
                                assertThat(detail.totalAmountVnd()).isEqualTo(2900000L);
                                assertThat(detail.lines()).hasSize(1);
                                assertThat(detail.lines().get(0).productName()).isEqualTo("Ghế ăn gỗ sồi Bắc Âu");
                                assertThat(detail.lines().get(0).quantity()).isEqualTo(2);
                                assertThat(querySvc.findOrders(mgr, null, null)).hasSize(1);
                        }
                } finally {
                        FileSystemUtils.deleteRecursively(tempDir);
                }
        }

        private Order createCompletedOrder(UserAccount seller,
                        FurnitureProduct product,
                        int quantity,
                        LocalDateTime customDateCreated) {
                Cart cart = new Cart();
                cartService.addItem(cart, product, quantity);
                Order order = salesService.checkout(cart, seller);

                if (customDateCreated != null) {
                        transactionTemplate.executeWithoutResult(status -> {
                                CriteriaBuilder cb = entityManager.getCriteriaBuilder();
                                CriteriaUpdate<Order> update = cb.createCriteriaUpdate(Order.class);
                                Root<Order> root = update.from(Order.class);
                                update.set(root.get("dateCreated"), customDateCreated);
                                update.where(cb.equal(root.get("orderIdentifier"), order.getId()));
                                entityManager.createQuery(update).executeUpdate();
                        });
                }
                return order;
        }
}
