
package vn.edu.qnu.furniture.inventory;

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

import org.junit.jupiter.api.Test;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductService;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:test-furniture-inventory;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@Transactional
class StockServiceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private StockService stockService;

    @Autowired
    private ProductService productService;

    @Autowired
    private StockReceiptRepository stockReceiptRepository;

    /**
     * TC-02-01: Manager xem được danh sách tồn kho.
     */
    @Test
    void tc02_01_managerCanViewInventory() throws Exception {
        mockMvc.perform(get("/inventory")
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("products"))
                .andExpect(model().attributeExists("stockMap"))
                .andExpect(model().attribute("isManager", true))
                .andExpect(content().string(containsString("CH-001")));
    }

    /**
     * TC-02-02: Employee xem được danh sách tồn kho.
     */
    @Test
    void tc02_02_employeeCanViewInventory() throws Exception {
        mockMvc.perform(get("/inventory")
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("products"))
                .andExpect(model().attributeExists("stockMap"))
                .andExpect(model().attribute("isManager", false));
    }

    /**
     * TC-02-03: Manager truy cập được trang nhập kho và lịch sử nhập.
     */
    @Test
    void tc02_03_managerCanViewImportPageAndReceiptHistory() throws Exception {
        mockMvc.perform(get("/inventory/import")
                        .with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("products"))
                .andExpect(model().attributeExists("receipts"))
                .andExpect(content().string(containsString("Nhập kho")));
    }

    /**
     * TC-02-04: Employee không được truy cập hoặc thực hiện nhập kho.
     */
    @Test
    void tc02_04_employeeCannotAccessImportPageOrSubmitImport()
            throws Exception {

        mockMvc.perform(get("/inventory/import")
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/inventory/import")
                        .with(csrf())
                        .with(user("employee").roles("EMPLOYEE"))
                        .param("productId", "invalid")
                        .param("quantity", "5"))
                .andExpect(status().isForbidden());
    }

    /**
     * TC-02-05: Nhập kho hợp lệ phải tăng tồn kho và lưu lịch sử.
     */
    @Test
    void tc02_05_managerImportsStockAndInventoryQuantityIncreases()
            throws Exception {

        FurnitureProduct product = productService
                .findByProductCode("CH-001")
                .orElseThrow();

        long stockBefore = stockService.getStockQuantity(product);
        int receiptCountBefore = stockReceiptRepository
                .findAllWithDetails().size();

        mockMvc.perform(post("/inventory/import")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("productId", product.getId().toString())
                        .param("quantity", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inventory/import"))
                .andExpect(flash().attribute(
                        "successMessage",
                        containsString("Nhập kho thành công")));

        assertThat(stockService.getStockQuantity(product))
                .isEqualTo(stockBefore + 5);

        List<StockReceipt> receipts = stockReceiptRepository
                .findAllWithDetails();

        assertThat(receipts).hasSize(receiptCountBefore + 1);

        StockReceipt latestReceipt = receipts.get(0);

        assertThat(latestReceipt.getProduct().getId())
                .isEqualTo(product.getId());

        assertThat(latestReceipt.getQuantity()).isEqualTo(5);
        assertThat(latestReceipt.getReceivedAt()).isNotNull();
        assertThat(latestReceipt.getReceivedBy().getUsername())
                .isEqualTo("manager");
    }

    /**
     * TC-02-06: Từ chối số lượng rỗng, 0, âm, thập phân và vượt giới hạn int.
     */
    @Test
    void tc02_06_importRejectsInvalidQuantityValues() throws Exception {

        FurnitureProduct product = productService
                .findByProductCode("CH-001")
                .orElseThrow();

        long stockBefore = stockService.getStockQuantity(product);
        int receiptCountBefore = stockReceiptRepository
                .findAllWithDetails().size();

        List<String> invalidQuantities = List.of(
                "0",
                "-1",
                "1.5",
                "2147483648"
        );

        for (String quantity : invalidQuantities) {
            mockMvc.perform(post("/inventory/import")
                            .with(csrf())
                            .with(user("manager").roles("MANAGER"))
                            .param("productId", product.getId().toString())
                            .param("quantity", quantity))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrl("/inventory/import"))
                    .andExpect(flash().attributeExists("errorMessage"));
        }

        // Kiểm tra riêng trường hợp không nhập số lượng.
        mockMvc.perform(post("/inventory/import")
                        .with(csrf())
                        .with(user("manager").roles("MANAGER"))
                        .param("productId", product.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attributeExists("errorMessage"));

        assertThat(stockService.getStockQuantity(product))
                .isEqualTo(stockBefore);

        assertThat(stockReceiptRepository.findAllWithDetails())
                .hasSize(receiptCountBefore);
    }

    /**
     * TC-02-07: StockService không chấp nhận số lượng bằng 0 hoặc âm.
     */
    @Test
    void tc02_07_stockServiceRejectsZeroAndNegativeQuantity() {

        FurnitureProduct product = productService
                .findByProductCode("CH-001")
                .orElseThrow();

        long stockBefore = stockService.getStockQuantity(product);
        int receiptCountBefore = stockReceiptRepository
                .findAllWithDetails().size();

        assertThatThrownBy(() -> stockService.importStock(
                product.getId(), 0, "manager"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("lớn hơn 0");

        assertThatThrownBy(() -> stockService.importStock(
                product.getId(), -5, "manager"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("lớn hơn 0");

        assertThat(stockService.getStockQuantity(product))
                .isEqualTo(stockBefore);

        assertThat(stockReceiptRepository.findAllWithDetails())
                .hasSize(receiptCountBefore);
    }

    /**
     * TC-02-08: Không nhập kho nếu sản phẩm không tồn tại.
     */
    @Test
    void tc02_08_stockServiceRejectsUnknownProduct() {

        int receiptCountBefore = stockReceiptRepository
                .findAllWithDetails().size();

        ProductIdentifier unknownProductId =
                ProductIdentifier.of("UNKNOWN-PRODUCT-ID");

        assertThatThrownBy(() -> stockService.importStock(
                unknownProductId, 5, "manager"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Sản phẩm không tồn tại");

        assertThat(stockReceiptRepository.findAllWithDetails())
                .hasSize(receiptCountBefore);
    }

    /**
     * TC-02-09: Không nhập kho nếu tài khoản người nhập không tồn tại.
     */
    @Test
    void tc02_09_stockServiceRejectsUnknownUsername() {

        FurnitureProduct product = productService
                .findByProductCode("CH-001")
                .orElseThrow();

        long stockBefore = stockService.getStockQuantity(product);
        int receiptCountBefore = stockReceiptRepository
                .findAllWithDetails().size();

        assertThatThrownBy(() -> stockService.importStock(
                product.getId(), 5, "unknown-user"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Không tìm thấy tài khoản");

        assertThat(stockService.getStockQuantity(product))
                .isEqualTo(stockBefore);

        assertThat(stockReceiptRepository.findAllWithDetails())
                .hasSize(receiptCountBefore);
    }
}
