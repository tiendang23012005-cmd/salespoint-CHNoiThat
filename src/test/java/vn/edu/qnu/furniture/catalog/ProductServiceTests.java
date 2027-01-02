package vn.edu.qnu.furniture.catalog;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.util.List;

import org.junit.jupiter.api.Test;
import org.salespointframework.core.DataInitializer;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.FileSystemUtils;

import vn.edu.qnu.furniture.FurnitureApplication;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:test-furniture-products;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ProductServiceTests {

    @Autowired
    private ProductService productService;

    @Autowired
    private UniqueInventory<UniqueInventoryItem> inventory;

    @Autowired
    private DataInitializer dataInitializer;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void tc01_01_employeeViews16ActiveProductsAcross4CategoriesWithStockBadges() throws Exception {
        List<FurnitureProduct> activeProducts = productService.findAllForRole(false);
        assertThat(activeProducts).hasSize(16);
        assertThat(activeProducts).allMatch(FurnitureProduct::isActive);
        assertThat(activeProducts.stream().map(FurnitureProduct::getFurnitureCategory).distinct())
                .containsExactlyInAnyOrder(FurnitureCategory.values());

        mockMvc.perform(get("/products").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("products", hasSize(16)))
                .andExpect(content().string(containsString("CH-001")))
                .andExpect(content().string(containsString("TB-005")))
                .andExpect(content().string(containsString("Hết hàng (0)")))
                .andExpect(content().string(containsString("CH-004")))
                .andExpect(content().string(containsString("TB-004")))
                .andExpect(content().string(containsString("DN-004")))
                .andExpect(content().string(containsString("Tồn thấp")))
                .andExpect(content().string(not(containsString("CH-005"))))
                .andExpect(content().string(not(containsString("KE-004"))));
    }

    @Test
    void tc01_02_employeeSearchesByNameAndCodeRespectingBr02() throws Exception {
        mockMvc.perform(get("/products").param("keyword", "gỗ sồi")
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CH-001")))
                .andExpect(content().string(containsString("TB-001")));

        mockMvc.perform(get("/products").param("keyword", "CH-001")
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("products", hasSize(1)))
                .andExpect(content().string(containsString("Ghế ăn gỗ sồi Bắc Âu")));

        mockMvc.perform(get("/products").param("keyword", "CH-005")
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("products", hasSize(0)))
                .andExpect(content().string(containsString("Không tìm thấy sản phẩm nào phù hợp")));
    }

    @Test
    void tc01_03_employeeViewsActiveDetailAndIsRedirectedFromDiscontinuedDetail() throws Exception {
        FurnitureProduct ch001 = productService.findByProductCode("CH-001").orElseThrow();
        FurnitureProduct ch005 = productService.findByProductCode("CH-005").orElseThrow();

        mockMvc.perform(get("/products/" + ch001.getId())
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CH-001")))
                .andExpect(content().string(containsString("Ghế ăn gỗ sồi Bắc Âu")))
                .andExpect(content().string(containsString("1.450.000 ₫")))
                .andExpect(content().string(containsString("Gỗ sồi tự nhiên")))
                .andExpect(content().string(containsString("52 × 48 × 82 cm")))
                .andExpect(content().string(containsString("Vàng gỗ tự nhiên")))
                .andExpect(content().string(containsString("Lắp sẵn")));

        mockMvc.perform(get("/products/" + ch005.getId())
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products"))
                .andExpect(flash().attribute("errorMessage", "Sản phẩm không tồn tại hoặc đã ngừng kinh doanh."));
    }

    @Test
    void tc01_04_managerViewsAll18ProductsOnListAndManagePages() throws Exception {
        mockMvc.perform(get("/products").with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("products", hasSize(18)))
                .andExpect(content().string(containsString("CH-005")))
                .andExpect(content().string(containsString("KE-004")))
                .andExpect(content().string(containsString("Đang kinh doanh")))
                .andExpect(content().string(containsString("Ngừng kinh doanh")));

        mockMvc.perform(get("/products/manage").with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(model().attribute("products", hasSize(18)))
                .andExpect(content().string(containsString("+ Thêm sản phẩm mới")))
                .andExpect(content().string(containsString("Sửa")))
                .andExpect(content().string(containsString("Ngừng bán")))
                .andExpect(content().string(containsString("Kinh doanh lại")));
    }

    @Test
    @Transactional
    void tc01_05_managerCreatesProductCH006WithZeroInventory() throws Exception {
        mockMvc.perform(post("/products/manage/new")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("productCode", "CH-006")
                        .param("name", "Ghế ăn gỗ tần bì")
                        .param("furnitureCategory", "CHAIR")
                        .param("priceVnd", "1650000")
                        .param("material", "Gỗ tần bì")
                        .param("color", "Nâu nhạt")
                        .param("lengthCm", "50")
                        .param("widthCm", "48")
                        .param("heightCm", "80")
                        .param("assembly", "PRE_ASSEMBLED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products/manage"))
                .andExpect(flash().attribute("successMessage", containsString("CH-006")));

        FurnitureProduct created = productService.findByProductCode("CH-006").orElseThrow();
        assertThat(created.getBusinessStatus()).isEqualTo(BusinessStatus.ACTIVE);
        assertThat(created.getCategories().toList()).contains(FurnitureCategory.CHAIR.getDisplayName());
        assertThat(inventory.findByProduct(created)).isPresent();
        assertThat(productService.getStockQuantity(created)).isZero();

        mockMvc.perform(get("/products/manage").with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CH-006")))
                .andExpect(content().string(containsString("Hết hàng (0)")));
    }

    @Test
    void tc01_06_managerRejectedOnDuplicateProductCodeBr12() throws Exception {
        int countBefore = productService.findAllForRole(true).size();

        mockMvc.perform(post("/products/manage/new")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("productCode", "ch-001")
                        .param("name", "Ghế trùng mã")
                        .param("furnitureCategory", "CHAIR")
                        .param("priceVnd", "1200000")
                        .param("material", "Gỗ sồi")
                        .param("color", "Nâu")
                        .param("lengthCm", "50")
                        .param("widthCm", "45")
                        .param("heightCm", "80")
                        .param("assembly", "PRE_ASSEMBLED"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Mã sản phẩm &#39;CH-001&#39; đã tồn tại trong hệ thống.")));

        assertThat(productService.findAllForRole(true)).hasSize(countBefore);
    }

    @Test
    void tc01_07_managerRejectedOnInvalidProductFieldsBr11() throws Exception {
        int countBefore = productService.findAllForRole(true).size();

        mockMvc.perform(post("/products/manage/new")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("productCode", "CH-999")
                        .param("name", "Ghế lỗi dữ liệu")
                        .param("furnitureCategory", "CHAIR")
                        .param("priceVnd", "0")
                        .param("material", "")
                        .param("color", "")
                        .param("lengthCm", "50")
                        .param("widthCm", "0")
                        .param("heightCm", "80")
                        .param("assembly", "PRE_ASSEMBLED"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("productForm", "priceVnd", "widthCm", "material", "color"))
                .andExpect(content().string(containsString("Giá bán phải là số nguyên dương lớn hơn 0")))
                .andExpect(content().string(containsString("Chiều rộng phải là số nguyên lớn hơn 0")))
                .andExpect(content().string(containsString("Chất liệu không được để trống")))
                .andExpect(content().string(containsString("Màu sắc không được để trống")));

        assertThat(productService.findAllForRole(true)).hasSize(countBefore);
        assertThat(productService.findByProductCode("CH-999")).isEmpty();
    }

    @Test
    @Transactional
    void tc01_08_managerUpdatesProductAndKeepsCodeReadOnly() throws Exception {
        FurnitureProduct ch006 = productService.createProduct(validForm("CH-006", "Ghế ăn gỗ tần bì"));

        mockMvc.perform(get("/products/manage/" + ch006.getId() + "/edit")
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("readonly=\"readonly\"")))
                .andExpect(content().string(containsString("CH-006")));

        mockMvc.perform(post("/products/manage/" + ch006.getId() + "/edit")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("productCode", "CH-CHANGED")
                        .param("name", "Ghế ăn gỗ tần bì cao cấp")
                        .param("furnitureCategory", "CHAIR")
                        .param("priceVnd", "1790000")
                        .param("material", "Gỗ tần bì")
                        .param("color", "Nâu nhạt")
                        .param("lengthCm", "50")
                        .param("widthCm", "48")
                        .param("heightCm", "84")
                        .param("assembly", "PRE_ASSEMBLED"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products/manage"))
                .andExpect(flash().attribute("successMessage", containsString("CH-006")));

        FurnitureProduct updated = productService.findById(ch006.getId()).orElseThrow();
        assertThat(updated.getProductCode()).isEqualTo("CH-006");
        assertThat(updated.getName()).isEqualTo("Ghế ăn gỗ tần bì cao cấp");
        assertThat(updated.getPriceVnd()).isEqualTo(1790000L);
        assertThat(updated.getHeightCm()).isEqualTo(84);

        mockMvc.perform(get("/products/" + updated.getId())
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ghế ăn gỗ tần bì cao cấp")))
                .andExpect(content().string(containsString("1.790.000 ₫")))
                .andExpect(content().string(containsString("50 × 48 × 84 cm")));
    }

    @Test
    @Transactional
    void tc01_09_managerDiscontinuesSoftDeleteAndReactivatesProduct() throws Exception {
        FurnitureProduct ch006 = productService.createProduct(validForm("CH-006", "Ghế ăn gỗ tần bì"));

        // Ngung kinh doanh (xoa mem)
        mockMvc.perform(post("/products/manage/" + ch006.getId() + "/discontinue")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products/manage"))
                .andExpect(flash().attribute("successMessage", containsString("Ngừng kinh doanh")));

        assertThat(productService.findById(ch006.getId())).isPresent();
        assertThat(productService.findById(ch006.getId()).orElseThrow().isDiscontinued()).isTrue();

        // An khoi danh sach cua employee
        mockMvc.perform(get("/products").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("CH-006"))));

        // Kinh doanh lai
        mockMvc.perform(post("/products/manage/" + ch006.getId() + "/activate")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/products/manage"))
                .andExpect(flash().attribute("successMessage", containsString("mở kinh doanh lại")));

        assertThat(productService.findById(ch006.getId()).orElseThrow().isActive()).isTrue();
        mockMvc.perform(get("/products").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("CH-006")));
    }

    @Test
    void tc01_10_employeeForbidden403AndH2FileRestartPersistenceIsSafe() throws Exception {
        // Phan quyen server-side 403
        mockMvc.perform(get("/products/manage").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/products/manage/new").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/products/manage/new").with(csrf()).with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isForbidden());

        // Chay lai DataInitializer tren cung context khong tao trung
        int countBefore = productService.findAllForRole(true).size();
        dataInitializer.initialize();
        assertThat(productService.findAllForRole(true)).hasSize(countBefore);

        // Kiem thu khoi dong lai thuc te tren tep H2 (NFR-08)
        Path tempDir = Files.createTempDirectory("furniture-h2-restart-");
        String jdbcUrl = "jdbc:h2:file:" + tempDir.resolve("furniture-db").toAbsolutePath().toString().replace("\\", "/");
        String[] args = {
                "--spring.main.web-application-type=none",
                "--spring.datasource.url=" + jdbcUrl,
                "--spring.jpa.hibernate.ddl-auto=update",
                "--spring.h2.console.enabled=false"
        };

        try {
            try (ConfigurableApplicationContext firstRun = SpringApplication.run(FurnitureApplication.class, args)) {
                ProductService svc1 = firstRun.getBean(ProductService.class);
                assertThat(svc1.findAllForRole(true)).hasSize(18);
                svc1.createProduct(validForm("CH-006", "Ghế ăn gỗ tần bì"));
                assertThat(svc1.findAllForRole(true)).hasSize(19);
            }

            try (ConfigurableApplicationContext secondRun = SpringApplication.run(FurnitureApplication.class, args)) {
                ProductService svc2 = secondRun.getBean(ProductService.class);
                assertThat(svc2.findAllForRole(true)).hasSize(19);
                assertThat(svc2.findByProductCode("CH-006")).isPresent();
                assertThat(svc2.getStockQuantity(svc2.findByProductCode("CH-006").orElseThrow())).isZero();
                assertThat(svc2.getStockQuantity(svc2.findByProductCode("CH-001").orElseThrow())).isEqualTo(15L);
            }
        } finally {
            FileSystemUtils.deleteRecursively(tempDir);
        }
    }

    private ProductForm validForm(String code, String name) {
        ProductForm form = new ProductForm();
        form.setProductCode(code);
        form.setName(name);
        form.setFurnitureCategory(FurnitureCategory.CHAIR);
        form.setPriceVnd(1650000L);
        form.setMaterial("Gỗ tần bì");
        form.setLengthCm(50);
        form.setWidthCm(48);
        form.setHeightCm(80);
        form.setColor("Nâu nhạt");
        form.setAssembly(AssemblyType.PRE_ASSEMBLED);
        return form;
    }
}
