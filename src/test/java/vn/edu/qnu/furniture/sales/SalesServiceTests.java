package vn.edu.qnu.furniture.sales;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Pageable;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.catalog.AssemblyType;
import vn.edu.qnu.furniture.catalog.BusinessStatus;
import vn.edu.qnu.furniture.catalog.FurnitureCategory;
import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductForm;
import vn.edu.qnu.furniture.catalog.ProductService;
import vn.edu.qnu.furniture.inventory.StockService;
import vn.edu.qnu.furniture.sales.OrderQueryService.OrderDetailView;
import vn.edu.qnu.furniture.sales.OrderQueryService.OrderLineView;

/**
 * Kiem thu tich hop nghiep vu ban hang & thanh toan mo phong (FR-09..FR-11, BR-01..BR-10).
 * Anh xa day du TC-04-01 den TC-04-10 tren H2 in-memory doc lap.
 */
@SpringBootTest
@AutoConfigureMockMvc
@RecordApplicationEvents
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:test-furniture-sales;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class SalesServiceTests {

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
    private OrderQueryService orderQueryService;

    @Autowired
    private OrderManagement<Order> orderManagement;

    @Autowired
    private UniqueInventory<UniqueInventoryItem> inventory;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationEvents applicationEvents;

    private UserAccount employee;

    @BeforeEach
    void setUp() {
        transactionTemplate.executeWithoutResult(status -> {
            List<Order> allOrders = orderManagement.findAll(Pageable.unpaged()).getContent();
            for (Order order : allOrders) {
                orderManagement.delete(order);
            }
        });

        employee = accountService.findByUsername("employee").orElseThrow();

        // Dam bao ton kho on dinh cho cac san pham dung trong kiem thu ban hang
        ensureExactStock("CH-001", 15);
        ensureExactStock("TB-001", 8);
        ensureExactStock("TB-004", 1);
    }

    /**
     * TC-04-01, TC-04-03, TC-04-08, TC-04-09:
     * Ban hang thanh cong tao don COMPLETED, tru ton kho dung 1 lan, xoa gio va phat OrderCompletedEvent.
     */
    @Test
    void tc04_01_checkoutSucceedsCreatesCompletedOrderDeductsStockOnceClearsCartAndPublishesEvent() {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        long stockBefore = stockService.getStockQuantity(ch001);

        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 2);

        Order order = salesService.checkout(cart, employee);

        assertThat(order).isNotNull();
        assertThat(order.getId()).isNotNull();
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(order.getTotal().getCurrency()).isEqualTo(FurnitureProduct.VND);
        assertThat(FurnitureProduct.toVndAmount(order.getTotal())).isEqualTo(2900000L);

        // BR-07: Ton kho giam dung 1 lan (khong bi tru 2 lan)
        assertThat(stockService.getStockQuantity(ch001)).isEqualTo(stockBefore - 2);

        // Gio hang duoc xoa sach sau khi ban thanh cong
        assertThat(cart.isEmpty()).isTrue();

        // Xac minh don da luu trong OrderManagement
        assertThat(orderManagement.get(order.getId())).isPresent();

        // Xac minh Observer: OrderCompletedEvent duoc phat dung voi don hang vua tao
        List<OrderCompletedEvent> events = applicationEvents.stream(OrderCompletedEvent.class).toList();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).order().getId()).isEqualTo(order.getId());

        // Kiem tra bao ve cua record OrderCompletedEvent
        assertThatThrownBy(() -> new OrderCompletedEvent(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    /**
     * TC-04-02, TC-04-04, TC-04-10:
     * Thieu ton kho -> tu choi giao dich kem loi tieng Viet ro rang, rollback don hang/ton kho va giu nguyen gio.
     */
    @Test
    void tc04_02_checkoutRejectsInsufficientStockAndRollsBackAllChanges() {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        long stockBefore = stockService.getStockQuantity(ch001);
        long orderCountBefore = orderQueryService.countAllOrders();
        int requestedQty = (int) stockBefore + 1;

        Cart cart = new Cart();
        cartService.addItem(cart, ch001, requestedQty);

        assertThatThrownBy(() -> salesService.checkout(cart, employee))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(ch001.getName())
                .hasMessageContaining("không đủ tồn kho")
                .hasMessageContaining(String.valueOf(requestedQty))
                .hasMessageContaining(String.valueOf(stockBefore));

        // Rollback hoan toan: khong sinh don, ton kho giu nguyen khong am, gio hang khong bi xoa
        assertThat(orderQueryService.countAllOrders()).isEqualTo(orderCountBefore);
        assertThat(stockService.getStockQuantity(ch001)).isEqualTo(stockBefore);
        assertThat(cart.isEmpty()).isFalse();
        assertThat(cart.getQuantity(ch001).getAmount().intValue()).isEqualTo(requestedQty);
        assertThat(applicationEvents.stream(OrderCompletedEvent.class).count()).isZero();
    }

    /**
     * BR-05, BR-06, BR-07 (tinh nguyen tu giao dich nhieu dong hang):
     * Dong 1 du ton nhung dong 2 thieu ton -> tu choi toan bo, khong tru ton dong 1.
     */
    @Test
    void tc04_03_multiItemCheckoutAtomicityRollsBackAllWhenSecondItemLacksStock() {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        FurnitureProduct tb004 = productService.findByProductCode("TB-004").orElseThrow();
        long ch001StockBefore = stockService.getStockQuantity(ch001);
        long tb004StockBefore = stockService.getStockQuantity(tb004);

        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 2); // Du ton (15)
        cartService.addItem(cart, tb004, 5); // Thieu ton (con 1)

        assertThatThrownBy(() -> salesService.checkout(cart, employee))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(tb004.getName())
                .hasMessageContaining("không đủ tồn kho");

        // Ca 2 san pham deu giu nguyen ton kho, khong tao don, gio van con du 2 dong
        assertThat(stockService.getStockQuantity(ch001)).isEqualTo(ch001StockBefore);
        assertThat(stockService.getStockQuantity(tb004)).isEqualTo(tb004StockBefore);
        assertThat(orderQueryService.countAllOrders()).isZero();
        assertThat(cart.size()).isEqualTo(2);
    }

    /**
     * TC-04-03, TC-04-05 (BR-04, BR-07):
     * Tong tien don hang nhieu san pham khop chinh xac tong gio hang VND va tru ton dung cho moi san pham.
     */
    @Test
    void tc04_04_multiItemCheckoutMatchesServerTotalVndAndDeductsAllStocks() {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow();
        long ch001Before = stockService.getStockQuantity(ch001);
        long tb001Before = stockService.getStockQuantity(tb001);

        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 2); // 2 x 1.450.000 = 2.900.000
        cartService.addItem(cart, tb001, 1); // 1 x 7.800.000 = 7.800.000

        long expectedTotal = FurnitureProduct.toVndAmount(cartService.calculateTotal(cart));
        assertThat(expectedTotal).isEqualTo(10700000L);

        Order order = salesService.checkout(cart, employee);

        assertThat(order.getTotal().getCurrency()).isEqualTo(FurnitureProduct.VND);
        assertThat(FurnitureProduct.toVndAmount(order.getTotal())).isEqualTo(expectedTotal);
        assertThat(stockService.getStockQuantity(ch001)).isEqualTo(ch001Before - 2);
        assertThat(stockService.getStockQuantity(tb001)).isEqualTo(tb001Before - 1);
        assertThat(cart.isEmpty()).isTrue();
    }

    /**
     * TC-04-06:
     * Tu choi gio hang rong, gio null va tai khoan nhan vien null.
     */
    @Test
    void tc04_05_checkoutRejectsEmptyCartNullCartAndNullSeller() {
        Cart emptyCart = new Cart();
        assertThatThrownBy(() -> salesService.checkout(emptyCart, employee))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Giỏ hàng đang trống");

        assertThatThrownBy(() -> salesService.checkout(null, employee))
                .isInstanceOf(IllegalArgumentException.class);

        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        Cart validCart = new Cart();
        cartService.addItem(validCart, ch001, 1);

        assertThatThrownBy(() -> salesService.checkout(validCart, null))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(orderQueryService.countAllOrders()).isZero();
    }

    /**
     * TC-04-07 (FR-11, BR-08):
     * Don hang luu ban sao ten & don gia tai thoi diem ban; khong thay doi khi san pham bi sua gia hoac ngung ban.
     */
    @Test
    void tc04_06_checkoutPreservesProductNameAndUnitPriceSnapshotAfterEditAndDiscontinueBr08() {
        ProductForm form = new ProductForm();
        form.setProductCode("CH-407");
        form.setName("Ghế thử nghiệm sao lưu giá BR-08");
        form.setFurnitureCategory(FurnitureCategory.CHAIR);
        form.setPriceVnd(1800000L);
        form.setMaterial("Gỗ sồi");
        form.setLengthCm(52);
        form.setWidthCm(48);
        form.setHeightCm(82);
        form.setColor("Nâu nhạt");
        form.setAssembly(AssemblyType.PRE_ASSEMBLED);

        FurnitureProduct product = productService.findByProductCode("CH-407")
                .orElseGet(() -> productService.createProduct(form));
        if (product.isDiscontinued()) {
            productService.changeStatus(product.getId(), BusinessStatus.ACTIVE);
            product = productService.findById(product.getId()).orElseThrow();
        }
        ensureExactStock("CH-407", 5);

        Cart cart = new Cart();
        cartService.addItem(cart, product, 2);

        Order order = salesService.checkout(cart, employee);
        assertThat(FurnitureProduct.toVndAmount(order.getTotal())).isEqualTo(3600000L);

        // Sau khi ban, doi ten, tang gia len 2.900.000 VND va ngung kinh doanh san pham
        ProductForm edited = ProductForm.fromProduct(product);
        edited.setName("Ghế đã đổi tên và tăng giá sau bán");
        edited.setPriceVnd(2900000L);
        productService.updateProduct(product.getId(), edited);
        productService.changeStatus(product.getId(), BusinessStatus.DISCONTINUED);

        // Kiem tra lai chi tiet don cu -> van giu nguyen ten goc va don gia 1.800.000 VND (BR-08)
        OrderDetailView detail = orderQueryService.findOrderDetailView(order.getId(), employee);
        assertThat(detail.status()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(detail.totalAmountVnd()).isEqualTo(3600000L);
        assertThat(detail.lines()).hasSize(1);

        OrderLineView line = detail.lines().get(0);
        assertThat(line.productName()).isEqualTo("Ghế thử nghiệm sao lưu giá BR-08");
        assertThat(line.unitPriceVnd()).isEqualTo(1800000L);
        assertThat(line.quantity()).isEqualTo(2);
        assertThat(line.lineTotalVnd()).isEqualTo(3600000L);
    }

    /**
     * BR-02:
     * Tu choi thanh toan neu san pham trong gio da bi ngung kinh doanh truoc khi xac nhan ban.
     */
    @Test
    void tc04_07_checkoutRejectsDiscontinuedProductInCartBr02() {
        ProductForm form = new ProductForm();
        form.setProductCode("CH-408");
        form.setName("Ghế ngừng bán trước lúc thanh toán");
        form.setFurnitureCategory(FurnitureCategory.CHAIR);
        form.setPriceVnd(1200000L);
        form.setMaterial("Gỗ thông");
        form.setLengthCm(45);
        form.setWidthCm(45);
        form.setHeightCm(78);
        form.setColor("Vàng sáng");
        form.setAssembly(AssemblyType.PRE_ASSEMBLED);

        FurnitureProduct product = productService.findByProductCode("CH-408")
                .orElseGet(() -> productService.createProduct(form));
        if (product.isDiscontinued()) {
            productService.changeStatus(product.getId(), BusinessStatus.ACTIVE);
            product = productService.findById(product.getId()).orElseThrow();
        }
        ensureExactStock("CH-408", 5);

        Cart cart = new Cart();
        cartService.addItem(cart, product, 1);

        // Quan ly ngung kinh doanh truoc khi nhan vien bam xac nhan thanh toan
        productService.changeStatus(product.getId(), BusinessStatus.DISCONTINUED);

        assertThatThrownBy(() -> salesService.checkout(cart, employee))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ngừng kinh doanh");

        assertThat(orderQueryService.countAllOrders()).isZero();
        assertThat(stockService.getStockQuantity(product)).isEqualTo(5L);
        assertThat(cart.isEmpty()).isFalse();
    }

    /**
     * MockMvc TC-04-01, TC-04-05, TC-04-08, TC-04-09:
     * Luong web GET /checkout -> POST /checkout/confirm thanh cong, hien ma don, tong tien, nut xem chi tiet va xoa gio.
     */
    @Test
    void tc04_08_mockMvcEmployeeCheckoutFlowRendersConfirmAndResultClearsCartAndDeductsStock() throws Exception {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        FurnitureProduct tb001 = productService.findByProductCode("TB-001").orElseThrow();
        long ch001Before = stockService.getStockQuantity(ch001);
        long tb001Before = stockService.getStockQuantity(tb001);

        MockHttpSession session = new MockHttpSession();
        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 2);
        cartService.addItem(cart, tb001, 1);
        session.setAttribute(CartService.CART_SESSION_KEY, cart);

        // Trang xac nhan thanh toan
        mockMvc.perform(get("/checkout")
                        .session(session)
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("hasStockWarning", false))
                .andExpect(content().string(containsString("CH-001")))
                .andExpect(content().string(containsString("TB-001")))
                .andExpect(content().string(containsString("10.700.000 ₫")));

        // Gui xac nhan thanh toan
        mockMvc.perform(post("/checkout/confirm")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("orderId"))
                .andExpect(content().string(containsString("Thanh toán thành công!")))
                .andExpect(content().string(containsString("10.700.000 ₫")))
                .andExpect(content().string(containsString("Hoàn tất")))
                .andExpect(content().string(containsString("Xem chi tiết đơn hàng")));

        assertThat(cart.isEmpty()).isTrue();
        assertThat(stockService.getStockQuantity(ch001)).isEqualTo(ch001Before - 2);
        assertThat(stockService.getStockQuantity(tb001)).isEqualTo(tb001Before - 1);
        assertThat(orderQueryService.countAllOrders()).isEqualTo(1L);
    }

    /**
     * MockMvc TC-04-02, TC-04-04, TC-04-10:
     * Giao dien /checkout/confirm hien thong bao loi thieu ton kho tieng Viet va giu nguyen gio + ton kho.
     */
    @Test
    void tc04_09_mockMvcCheckoutConfirmShowsShortageErrorAndPreservesCartAndStock() throws Exception {
        FurnitureProduct tb004 = productService.findByProductCode("TB-004").orElseThrow();
        long stockBefore = stockService.getStockQuantity(tb004); // 1

        MockHttpSession session = new MockHttpSession();
        Cart cart = new Cart();
        cartService.addItem(cart, tb004, 5);
        session.setAttribute(CartService.CART_SESSION_KEY, cart);

        mockMvc.perform(get("/checkout")
                        .session(session)
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("hasStockWarning", true))
                .andExpect(content().string(containsString("Không đủ hàng")));

        mockMvc.perform(post("/checkout/confirm")
                        .session(session)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errorMessage"))
                .andExpect(content().string(containsString("không đủ tồn kho")))
                .andExpect(content().string(containsString(tb004.getName())));

        assertThat(stockService.getStockQuantity(tb004)).isEqualTo(stockBefore);
        assertThat(orderQueryService.countAllOrders()).isZero();
        assertThat(cart.isEmpty()).isFalse();
        assertThat(cart.getQuantity(tb004).getAmount().intValue()).isEqualTo(5);
    }

    /**
     * MockMvc TC-04-06 & BR-09:
     * Gio rong bi chan chuyen ve /cart; MANAGER truy cap /checkout va /checkout/confirm bi chan HTTP 403.
     */
    @Test
    void tc04_10_mockMvcCheckoutRejectsEmptyCartAndForbidsManagerWith403() throws Exception {
        MockHttpSession emptySession = new MockHttpSession();

        mockMvc.perform(get("/checkout")
                        .session(emptySession)
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));

        mockMvc.perform(post("/checkout/confirm")
                        .session(emptySession)
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"))
                .andExpect(flash().attribute("errorMessage", containsString("Giỏ hàng đang trống")));

        // BR-09: MANAGER khong duoc truy cap /checkout/**
        mockMvc.perform(get("/checkout").with(user("manager").roles("MANAGER")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/checkout/confirm")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isForbidden());
    }

    private void ensureExactStock(String productCode, long targetQuantity) {
        transactionTemplate.executeWithoutResult(status -> {
            FurnitureProduct product = productService.findByProductCode(productCode).orElseThrow();
            UniqueInventoryItem item = inventory.findByProduct(product).orElseThrow();
            long current = item.getQuantity().getAmount().longValue();
            long diff = targetQuantity - current;
            if (diff > 0) {
                item.increaseQuantity(Quantity.of(diff));
                inventory.save(item);
            } else if (diff < 0) {
                item.decreaseQuantity(Quantity.of(-diff));
                inventory.save(item);
            }
        });
    }
}

