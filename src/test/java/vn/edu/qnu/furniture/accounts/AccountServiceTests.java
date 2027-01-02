package vn.edu.qnu.furniture.accounts;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.salespointframework.order.Cart;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.FileSystemUtils;

import vn.edu.qnu.furniture.FurnitureApplication;
import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductService;
import vn.edu.qnu.furniture.inventory.StockService;
import vn.edu.qnu.furniture.sales.CartService;
import vn.edu.qnu.furniture.sales.OrderQueryService;
import vn.edu.qnu.furniture.sales.OrderQueryService.OrderDetailView;
import vn.edu.qnu.furniture.sales.SalesService;

/**
 * Kiem thu khung xac thuc, phan quyen va quan ly tai khoan sau V1 (FR-01, FR-02, FR-13, BR-09, NFR-02, NFR-08).
 * Phu day du cac kich ban Luot 0 (TC-00-01 den TC-00-18).
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:test-furniture-accounts;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class AccountServiceTests {

    @Autowired
    private AccountService accountService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ProductService productService;

    @Autowired
    private StockService stockService;

    @Autowired
    private CartService cartService;

    @Autowired
    private SalesService salesService;

    @Autowired
    private OrderQueryService orderQueryService;

    @Autowired
    private OrderManagement<Order> orderManagement;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private MockMvc mockMvc;

    private AccountForm newForm() {
        String name = "tk" + UUID.randomUUID().toString().substring(0, 8);
        AccountForm form = new AccountForm();
        form.setUsername(name);
        form.setFullName("Lê Văn Thử");
        form.setEmail(name + "@qnu.local");
        form.setPassword("Test@123");
        return form;
    }

    @Test
    void createsChangesRoleDeactivatesAndRestores() {
        AccountForm form = newForm();
        String id = accountService.createAccount(form).getId().toString();

        form.setRole(Roles.MANAGER_NAME);
        form.setPassword("");
        accountService.updateAccount(id, form, "manager");
        assertThat(accountService.getForm(id).getRole()).isEqualTo(Roles.MANAGER_NAME);

        accountService.deactivate(id, "manager");
        assertThat(accountService.findByUsername(form.getUsername()).orElseThrow().isEnabled()).isFalse();

        accountService.restore(id);
        assertThat(accountService.findByUsername(form.getUsername()).orElseThrow().isEnabled()).isTrue();

        // Ha ve EMPLOYEE de khong anh huong bai test kiem tra quan ly cuoi cung
        form.setRole(Roles.EMPLOYEE_NAME);
        accountService.updateAccount(id, form, "manager");
    }

    @Test
    void rejectsDuplicateUsername() {
        AccountForm form = newForm();
        accountService.createAccount(form);
        assertThatThrownBy(() -> accountService.createAccount(form))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã tồn tại");

        AccountForm dupEmail = newForm();
        dupEmail.setEmail(form.getEmail());
        assertThatThrownBy(() -> accountService.createAccount(dupEmail))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã được dùng");
    }

    @Test
    void managerCannotDeleteOrDemoteSelf() {
        String id = accountService.findByUsername("manager").orElseThrow().getId().toString();
        assertThatThrownBy(() -> accountService.deactivate(id, "manager"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không thể xóa tài khoản đang đăng nhập");

        AccountForm form = accountService.getForm(id);
        form.setRole(Roles.EMPLOYEE_NAME);
        assertThatThrownBy(() -> accountService.updateAccount(id, form, "manager"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không thể tự hạ quyền");
    }

    /**
     * TC-00-01 & V1 (go /register):
     * Nguoi dung chua dang nhap bi chuyen huong ve /login; duong dan /register cong khai da bi go bo.
     */
    @Test
    void tc00_01_unauthenticatedUsersRedirectedToLoginAndRegisterIsRemoved() throws Exception {
        mockMvc.perform(get("/manager/dashboard"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/products"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/manager/accounts"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        // Duong dan tu dang ky /register khong con ton tai cong khai sau V1
        mockMvc.perform(get("/register"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));

        mockMvc.perform(get("/register").with(user("manager").roles("MANAGER")))
                .andExpect(status().isNotFound());
    }

    /**
     * TC-00-02:
     * Dang nhap that bang tai khoan manager/Manager@123 chuyen vao /manager/dashboard.
     */
    @Test
    void tc00_02_managerLogsInWithRealCredentialsAndOpensDashboard() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "manager")
                        .param("password", "Manager@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/manager/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Quản lý sản phẩm")))
                .andExpect(content().string(containsString("Quản lý tài khoản")))
                .andExpect(content().string(containsString("/manager/accounts")))
                .andExpect(content().string(not(containsString("Đang phát triển"))));
    }

    /**
     * TC-00-03:
     * Dang nhap that bang tai khoan employee/Employee@123 chuyen vao /employee/dashboard va an menu quan ly.
     */
    @Test
    void tc00_03_employeeLogsInWithRealCredentialsAndOpensDashboard() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "employee")
                        .param("password", "Employee@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard"))
                .andReturn();

        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/employee/dashboard").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Giỏ hàng")))
                .andExpect(content().string(containsString("Đơn hàng của tôi")))
                .andExpect(content().string(not(containsString("/products/manage"))))
                .andExpect(content().string(not(containsString("/inventory/import"))))
                .andExpect(content().string(not(containsString("/orders/all"))))
                .andExpect(content().string(not(containsString("/manager/accounts"))));
    }

    /**
     * TC-00-04:
     * Sai mat khau chuyen ve /login?error va hien thong bao loi tieng Viet.
     */
    @Test
    void tc00_04_wrongPasswordRedirectsToLoginErrorWithVietnameseMessage() throws Exception {
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "manager")
                        .param("password", "sai123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error"));

        mockMvc.perform(get("/login").param("error", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tên đăng nhập hoặc mật khẩu không đúng")));
    }

    /**
     * TC-00-05 & TC-00-06 (FR-13):
     * Quan ly them tai khoan moi qua web, tai khoan moi dang nhap duoc; tu choi trung username/email.
     */
    @Test
    void tc00_05_06_managerCreatesAccountViaWebRejectsDuplicatesAndNewUserCanLogin() throws Exception {
        String username = "nv" + UUID.randomUUID().toString().substring(0, 6);
        String email = username + "@qnu.local";

        mockMvc.perform(get("/manager/accounts").with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("manager")))
                .andExpect(content().string(containsString("employee")));

        mockMvc.perform(post("/manager/accounts/new")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("username", username)
                        .param("fullName", "Nguyễn Văn Test")
                        .param("email", email)
                        .param("password", "Test@123")
                        .param("role", "EMPLOYEE"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/manager/accounts"))
                .andExpect(flash().attribute("successMessage", containsString("Đã thêm tài khoản")));

        // Tai khoan moi dang nhap duoc vao /employee/dashboard
        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", username)
                        .param("password", "Test@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/employee/dashboard"));

        // TC-00-06: Trung username -> giu nguyen form va bao loi tieng Viet
        mockMvc.perform(post("/manager/accounts/new")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("username", "manager")
                        .param("fullName", "Trùng Tên")
                        .param("email", "khac" + email)
                        .param("password", "Test@123")
                        .param("role", "EMPLOYEE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("đã tồn tại")));

        // Trung email -> giu nguyen form va bao loi tieng Viet
        mockMvc.perform(post("/manager/accounts/new")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("username", "khac" + username)
                        .param("fullName", "Trùng Email")
                        .param("email", email)
                        .param("password", "Test@123")
                        .param("role", "EMPLOYEE"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("đã được dùng")));
    }

    /**
     * TC-00-07 (FR-01):
     * Dang xuat huy phien va chuyen ve /login?logout; truy cap lai /dashboard bi day ve /login.
     */
    @Test
    void tc00_07_logoutInvalidatesSessionAndBlocksDashboard() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", "employee")
                        .param("password", "Employee@123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

        mockMvc.perform(post("/logout")
                        .session(session)
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?logout"));

        mockMvc.perform(get("/login").param("logout", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Bạn đã đăng xuất khỏi hệ thống")));

        mockMvc.perform(get("/dashboard").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    /**
     * TC-00-08, TC-00-09, TC-00-18 (BR-09):
     * Chan 403 phia may chu khi EMPLOYEE vao trang quan ly/H2 Console va khi MANAGER vao trang ban hang.
     */
    @Test
    void tc00_08_09_18_enforces403AuthorizationForEmployeeAndManager() throws Exception {
        // EMPLOYEE bi chan 403 tren toan bo trang quan ly va /h2-console
        for (String managerOnlyPath : new String[] {
                "/manager/dashboard",
                "/products/manage",
                "/inventory/import",
                "/orders/all",
                "/manager/accounts",
                "/manager/accounts/new",
                "/h2-console"
        }) {
            mockMvc.perform(get(managerOnlyPath).with(user("employee").roles("EMPLOYEE")))
                    .andExpect(status().isForbidden());
        }

        // MANAGER bi chan 403 tren toan bo trang ban hang
        for (String employeeOnlyPath : new String[] {
                "/employee/dashboard",
                "/cart",
                "/checkout"
        }) {
            mockMvc.perform(get(employeeOnlyPath).with(user("manager").roles("MANAGER")))
                    .andExpect(status().isForbidden());
        }
    }

    /**
     * TC-00-10:
     * Cac tuyen chuc nang tu Dashboard cua MANAGER va EMPLOYEE deu mo dung trang hoat dong (khong loi 404/500).
     */
    @Test
    void tc00_10_allDashboardFeatureRoutesLoadCleanlyWithoutErrors() throws Exception {
        for (String managerRoute : new String[] {
                "/manager/dashboard", "/products", "/products/manage",
                "/inventory", "/inventory/import", "/orders/all",
                "/manager/accounts", "/account/profile"
        }) {
            mockMvc.perform(get(managerRoute).with(user("manager").roles("MANAGER")))
                    .andExpect(status().isOk());
        }

        for (String employeeRoute : new String[] {
                "/employee/dashboard", "/products", "/inventory",
                "/cart", "/orders", "/account/profile"
        }) {
            mockMvc.perform(get(employeeRoute).with(user("employee").roles("EMPLOYEE")))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(get("/checkout").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cart"));
    }

    /**
     * TC-00-11 & TC-00-12 (NFR-02, NFR-08):
     * Mat khau luu dang ma hoa (khong plain text) va tai khoan tao moi luu ben tren tep H2 khi khoi dong lai.
     */
    @Test
    void tc00_11_12_passwordsAreEncryptedAndAccountsPersistAcrossH2FileRestart() throws Exception {
        // NFR-02: Mat khau khong luu van ban thuan
        UserAccount mgr = accountService.findByUsername("manager").orElseThrow();
        UserAccount emp = accountService.findByUsername("employee").orElseThrow();
        String mgrHash = mgr.getPassword().toString();
        String empHash = emp.getPassword().toString();
        assertThat(mgrHash).doesNotContain("Manager@123");
        assertThat(empHash).doesNotContain("Employee@123");
        assertThat(passwordEncoder.matches("Manager@123", mgrHash)).isTrue();
        assertThat(passwordEncoder.matches("Employee@123", empHash)).isTrue();

        // NFR-08: Khoi dong lai 2 lan tren tep H2 doc lap (don sach sau khi chay)
        Path tempDir = Files.createTempDirectory("furniture-h2-accounts-restart-");
        String jdbcUrl = "jdbc:h2:file:" + tempDir.resolve("furniture-db").toAbsolutePath().toString().replace("\\", "/");
        String[] args = {
                "--spring.main.web-application-type=none",
                "--spring.datasource.url=" + jdbcUrl,
                "--spring.jpa.hibernate.ddl-auto=update",
                "--spring.h2.console.enabled=false"
        };

        try {
            try (ConfigurableApplicationContext firstRun = SpringApplication.run(FurnitureApplication.class, args)) {
                AccountService accSvc1 = firstRun.getBean(AccountService.class);
                assertThat(accSvc1.countAllAccounts()).isEqualTo(2L);

                AccountForm nvForm = new AccountForm();
                nvForm.setUsername("nvtest");
                nvForm.setFullName("Nhân Viên Kiểm Thử");
                nvForm.setEmail("nvtest@qnu.local");
                nvForm.setPassword("Test@123");
                nvForm.setRole(Roles.EMPLOYEE_NAME);
                accSvc1.createAccount(nvForm);

                assertThat(accSvc1.countAllAccounts()).isEqualTo(3L);
            }

            try (ConfigurableApplicationContext secondRun = SpringApplication.run(FurnitureApplication.class, args)) {
                AccountService accSvc2 = secondRun.getBean(AccountService.class);
                PasswordEncoder encoder2 = secondRun.getBean(PasswordEncoder.class);

                assertThat(accSvc2.countAllAccounts()).isEqualTo(3L);
                UserAccount reloaded = accSvc2.findByUsername("nvtest").orElseThrow();
                assertThat(reloaded.isEnabled()).isTrue();
                assertThat(reloaded.getPassword().toString()).doesNotContain("Test@123");
                assertThat(encoder2.matches("Test@123", reloaded.getPassword().toString())).isTrue();
            }
        } finally {
            FileSystemUtils.deleteRecursively(tempDir);
        }
    }

    /**
     * TC-00-13, TC-00-14, TC-00-15 (FR-13):
     * Sua ho ten & dat lai mat khau, doi vai tro, vo hieu hoa (van giu ten tren don cu) va khoi phuc tai khoan.
     */
    @Test
    void tc00_13_14_15_editPasswordChangeRoleDeactivateKeepsOrderSellerNameAndRestore() throws Exception {
        AccountForm form = newForm();
        form.setFullName("Trần Thị Bán Hàng");
        UserAccount created = accountService.createAccount(form);
        String id = created.getId().toString();
        String username = form.getUsername();

        // Tao 1 don hang cho tai khoan nay de xac minh sau khi vo hieu hoa don cu van giu ten nguoi lap
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        if (stockService.getStockQuantity(ch001) < 2) {
            stockService.importStock(ch001.getId(), 5, "manager");
        }
        Cart cart = new Cart();
        cartService.addItem(cart, ch001, 1);
        Order oldOrder = salesService.checkout(cart, created);

        try {
            // TC-00-13: Sua ho ten va dat lai mat khau Moi@1234
            mockMvc.perform(post("/manager/accounts/" + id + "/edit")
                            .with(csrf())
                            .with(user("manager").roles("MANAGER"))
                            .param("username", username)
                            .param("fullName", "Trần Thị Đã Sửa")
                            .param("email", form.getEmail())
                            .param("password", "Moi@1234")
                            .param("role", "EMPLOYEE"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/manager/accounts"))
                    .andExpect(flash().attribute("successMessage", containsString("Đã cập nhật")));

            assertThat(accountService.getDisplayNameByUsername(username)).isEqualTo("Trần Thị Đã Sửa");

            // Mat khau cu khong dang nhap duoc, mat khau moi dang nhap thanh cong
            mockMvc.perform(post("/login").with(csrf())
                            .param("username", username)
                            .param("password", "Test@123"))
                    .andExpect(redirectedUrl("/login?error"));

            mockMvc.perform(post("/login").with(csrf())
                            .param("username", username)
                            .param("password", "Moi@1234"))
                    .andExpect(redirectedUrl("/employee/dashboard"));

            // TC-00-14: Doi vai tro sang MANAGER -> dang nhap vao /manager/dashboard
            mockMvc.perform(post("/manager/accounts/" + id + "/edit")
                            .with(csrf())
                            .with(user("manager").roles("MANAGER"))
                            .param("username", username)
                            .param("fullName", "Trần Thị Đã Sửa")
                            .param("email", form.getEmail())
                            .param("password", "")
                            .param("role", "MANAGER"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/manager/accounts"));

            mockMvc.perform(post("/login").with(csrf())
                            .param("username", username)
                            .param("password", "Moi@1234"))
                    .andExpect(redirectedUrl("/manager/dashboard"));

            // TC-00-15: Vo hieu hoa -> khong dang nhap duoc, nhung don hang cu van hien dung ten nguoi lap
            mockMvc.perform(post("/manager/accounts/" + id + "/delete")
                            .with(csrf())
                            .with(user("manager").roles("MANAGER")))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/manager/accounts"))
                    .andExpect(flash().attribute("successMessage", containsString("vô hiệu hóa")));

            mockMvc.perform(post("/login").with(csrf())
                            .param("username", username)
                            .param("password", "Moi@1234"))
                    .andExpect(redirectedUrl("/login?error"));

            UserAccount managerAcc = accountService.findByUsername("manager").orElseThrow();
            OrderDetailView detail = orderQueryService.findOrderDetailView(oldOrder.getId(), managerAcc);
            assertThat(detail.sellerName()).isEqualTo("Trần Thị Đã Sửa");
            assertThat(detail.sellerUsername()).isEqualTo(username);

            // Khoi phuc -> dang nhap lai binh thuong
            mockMvc.perform(post("/manager/accounts/" + id + "/restore")
                            .with(csrf())
                            .with(user("manager").roles("MANAGER")))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/manager/accounts"))
                    .andExpect(flash().attribute("successMessage", containsString("khôi phục")));

            mockMvc.perform(post("/login").with(csrf())
                            .param("username", username)
                            .param("password", "Moi@1234"))
                    .andExpect(redirectedUrl("/manager/dashboard"));
        } finally {
            // Tra vai tro ve EMPLOYEE va don don hang test
            AccountForm cleanup = accountService.getForm(id);
            cleanup.setRole(Roles.EMPLOYEE_NAME);
            cleanup.setPassword("");
            accountService.updateAccount(id, cleanup, "manager");
            transactionTemplate.executeWithoutResult(s -> orderManagement.delete(oldOrder));
        }
    }

    /**
     * TC-00-16 & TC-00-17 (BR-14, BR-15, SessionRefreshConfig):
     * Khong cho xoa/ha quyen quan ly cuoi cung; phien dang mo cua tai khoan bi doi vai tro hoac bi khoa se bi day ve /login?changed.
     */
    @Test
    void tc00_16_17_protectsLastActiveManagerAndInvalidatesChangedSessions() throws Exception {
        // BR-15: Khi manager la quan ly hoat dong duy nhat, khong duoc vo hieu hoa hay ha quyen
        String managerId = accountService.findByUsername("manager").orElseThrow().getId().toString();
        assertThatThrownBy(() -> accountService.deactivate(managerId, "another-actor"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ít nhất một quản lý");

        AccountForm demoteLast = accountService.getForm(managerId);
        demoteLast.setRole(Roles.EMPLOYEE_NAME);
        assertThatThrownBy(() -> accountService.updateAccount(managerId, demoteLast, "another-actor"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ít nhất một quản lý");

        // TC-00-17: Phien dang mo bi vo hieu hoa -> SessionRefreshConfig huy phien va chuyen ve /login?changed
        AccountForm empForm = newForm();
        UserAccount emp = accountService.createAccount(empForm);
        String empId = emp.getId().toString();

        MvcResult login1 = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", empForm.getUsername())
                        .param("password", "Test@123"))
                .andExpect(redirectedUrl("/employee/dashboard"))
                .andReturn();
        MockHttpSession activeSession1 = (MockHttpSession) login1.getRequest().getSession(false);

        mockMvc.perform(get("/employee/dashboard").session(activeSession1))
                .andExpect(status().isOk());

        // Quan ly vo hieu hoa tai khoan khi phien dang mo
        accountService.deactivate(empId, "manager");

        mockMvc.perform(get("/employee/dashboard").session(activeSession1))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?changed"));

        mockMvc.perform(get("/login").param("changed", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Tài khoản của bạn đã thay đổi")));

        // Khoi phuc, dang nhap lai, roi doi vai tro -> phien cu cung bi day ve /login?changed
        accountService.restore(empId);
        MvcResult login2 = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("username", empForm.getUsername())
                        .param("password", "Test@123"))
                .andExpect(redirectedUrl("/employee/dashboard"))
                .andReturn();
        MockHttpSession activeSession2 = (MockHttpSession) login2.getRequest().getSession(false);

        try {
            AccountForm promote = accountService.getForm(empId);
            promote.setRole(Roles.MANAGER_NAME);
            promote.setPassword("");
            accountService.updateAccount(empId, promote, "manager");

            mockMvc.perform(get("/employee/dashboard").session(activeSession2))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/login?changed"));
        } finally {
            AccountForm revert = accountService.getForm(empId);
            revert.setRole(Roles.EMPLOYEE_NAME);
            revert.setPassword("");
            accountService.updateAccount(empId, revert, "manager");
        }
    }
}
