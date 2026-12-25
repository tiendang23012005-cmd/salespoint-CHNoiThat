package vn.edu.qnu.furniture.config;

import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.Password.UnencryptedPassword;
import org.salespointframework.useraccount.Role;
import org.salespointframework.useraccount.UserAccount;
import org.salespointframework.useraccount.UserAccountManagement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.qnu.furniture.accounts.Roles;
import vn.edu.qnu.furniture.catalog.AssemblyType;
import vn.edu.qnu.furniture.catalog.BusinessStatus;
import vn.edu.qnu.furniture.catalog.FurnitureCategory;
import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductService;

/**
 * Khoi tao du lieu mau khi ung dung khoi dong (package config theo class-glossary.md muc 5).
 * Luot 0: khoi tao 2 tai khoan mau (MANAGER, EMPLOYEE), kiem tra ton tai truoc de an toan khi restart H2 (NFR-08).
 * Luot 1 (Manh): bo sung seed 18 san pham FurnitureProduct (du 4 danh muc, co SP ngung kinh doanh,
 * SP ton kho thap va SP het hang) kem ton kho UniqueInventoryItem an toan khi khoi dong lai.
 */
@Component
@Order(10)
public class DataInitializer implements org.salespointframework.core.DataInitializer {

    private static final Logger LOG = LoggerFactory.getLogger(DataInitializer.class);

    private final UserAccountManagement userAccountManagement;
    private final ProductService productService;
    private final UniqueInventory<UniqueInventoryItem> inventory;

    public DataInitializer(UserAccountManagement userAccountManagement,
                           ProductService productService,
                           UniqueInventory<UniqueInventoryItem> inventory) {
        this.userAccountManagement = userAccountManagement;
        this.productService = productService;
        this.inventory = inventory;
    }

    @Override
    @Transactional
    public void initialize() {
        seedAccount(
                "manager",
                "Manager@123",
                "Quản lý",
                "Cửa hàng",
                "manager@qnu-furniture.local",
                Roles.MANAGER
        );
        seedAccount(
                "employee",
                "Employee@123",
                "Nhân viên",
                "Bán hàng",
                "employee@qnu-furniture.local",
                Roles.EMPLOYEE
        );

        seedSampleProducts();
    }

    private void seedAccount(String username,
                             String rawPassword,
                             String lastName,
                             String firstName,
                             String email,
                             Role role) {
        if (userAccountManagement.findByUsername(username).isPresent()) {
            return;
        }
        UserAccount account = userAccountManagement.create(
                username,
                UnencryptedPassword.of(rawPassword),
                role
        );
        account.setLastname(lastName);
        account.setFirstname(firstName);
        account.setEmail(email);
        userAccountManagement.save(account);
        LOG.info("Da khoi tao tai khoan mau '{}' voi vai tro {}", username, role.getName());
    }

    private void seedSampleProducts() {
        // Nhom Ghe (CHAIR) - 5 san pham (co 1 SP ton thap CH-004, 1 SP ngung kinh doanh CH-005)
        seedProduct("CH-001", "Ghế ăn gỗ sồi Bắc Âu", 1450000L, FurnitureCategory.CHAIR,
                "Gỗ sồi tự nhiên", 52, 48, 82, "Vàng gỗ tự nhiên",
                BusinessStatus.ACTIVE, AssemblyType.PRE_ASSEMBLED, 15);
        seedProduct("CH-002", "Ghế thư giãn bọc vải bố", 2890000L, FurnitureCategory.CHAIR,
                "Khung gỗ tần bì, vải bố", 74, 70, 88, "Xám ghi",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 10);
        seedProduct("CH-003", "Ghế làm việc công thái học lưng lưới", 3250000L, FurnitureCategory.CHAIR,
                "Nhựa PP, lưới thoáng khí, chân thép", 64, 62, 118, "Đen tuyền",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 12);
        seedProduct("CH-004", "Ghế quầy bar chân sắt đệm da", 1150000L, FurnitureCategory.CHAIR,
                "Thép sơn tĩnh điện, da PU", 44, 44, 96, "Nâu bò",
                BusinessStatus.ACTIVE, AssemblyType.PRE_ASSEMBLED, 2); // Ton kho thap (demo thieu hang)
        seedProduct("CH-005", "Ghế đẩu gỗ thông cổ điển", 480000L, FurnitureCategory.CHAIR,
                "Gỗ thông ghép thanh", 35, 35, 45, "Nâu cánh gián",
                BusinessStatus.DISCONTINUED, AssemblyType.PRE_ASSEMBLED, 4); // Ngung kinh doanh (BR-02)

        // Nhom Ban (TABLE) - 5 san pham (co 1 SP ton thap TB-004, 1 SP het hang TB-005)
        seedProduct("TB-001", "Bàn ăn 6 người mặt gỗ sồi", 7800000L, FurnitureCategory.TABLE,
                "Gỗ sồi nguyên khối", 160, 85, 75, "Nâu sồi ấm",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 8);
        seedProduct("TB-002", "Bàn trà phòng khách mặt đá ceramic", 4200000L, FurnitureCategory.TABLE,
                "Đá ceramic, khung sắt sơn tĩnh điện", 110, 60, 42, "Trắng vân mây",
                BusinessStatus.ACTIVE, AssemblyType.PRE_ASSEMBLED, 9);
        seedProduct("TB-003", "Bàn làm việc gỗ MDF chống ẩm 1m4", 2450000L, FurnitureCategory.TABLE,
                "Gỗ MDF phủ melamine, chân thép", 140, 65, 75, "Vân sồi sáng",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 14);
        seedProduct("TB-004", "Bàn trang điểm kèm gương tròn LED", 3650000L, FurnitureCategory.TABLE,
                "Gỗ MDF lõi xanh, gương thủy tinh", 100, 45, 132, "Trắng kem",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 1); // Ton kho thap (demo thieu hang)
        seedProduct("TB-005", "Bàn góc sofa khung kim loại mạ vàng", 1350000L, FurnitureCategory.TABLE,
                "Kim loại sơn mạ, kính cường lực", 50, 50, 55, "Vàng đồng",
                BusinessStatus.ACTIVE, AssemblyType.PRE_ASSEMBLED, 0); // Het hang (ton = 0)

        // Nhom Ke (SHELF) - 4 san pham (co 1 SP ngung kinh doanh KE-004)
        seedProduct("KE-001", "Kệ sách đứng 5 tầng khung sắt gỗ", 2150000L, FurnitureCategory.SHELF,
                "Gỗ cao su, khung sắt hộp", 80, 32, 175, "Nâu óc chó - Đen",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 11);
        seedProduct("KE-002", "Kệ tivi phòng khách 2m phong cách tối giản", 5400000L, FurnitureCategory.SHELF,
                "Gỗ MDF phủ veneer sồi", 200, 40, 48, "Gỗ sồi tự nhiên",
                BusinessStatus.ACTIVE, AssemblyType.PRE_ASSEMBLED, 6);
        seedProduct("KE-003", "Kệ giày 4 tầng cửa nan gỗ thoáng khí", 1890000L, FurnitureCategory.SHELF,
                "Gỗ cao su tự nhiên", 90, 34, 95, "Vàng mật ong",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 13);
        seedProduct("KE-004", "Kệ treo tường thanh ngang bộ 3 chiếc", 690000L, FurnitureCategory.SHELF,
                "Gỗ MDF sơn PU", 80, 18, 12, "Trắng mờ",
                BusinessStatus.DISCONTINUED, AssemblyType.SELF_ASSEMBLY, 3); // Ngung kinh doanh (BR-02)

        // Nhom Den trang tri (LAMP) - 4 san pham (co 1 SP ton thap DN-004)
        seedProduct("DN-001", "Đèn cây đứng chao vải phòng khách", 1680000L, FurnitureCategory.LAMP,
                "Kim loại sơn tĩnh điện, chao vải lanh", 38, 38, 162, "Kem - Đen mờ",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 10);
        seedProduct("DN-002", "Đèn bàn ngủ gốm sứ phong cách Nhật", 890000L, FurnitureCategory.LAMP,
                "Gốm sứ tráng men, chao vải", 26, 26, 44, "Xanh rêu nhạt",
                BusinessStatus.ACTIVE, AssemblyType.PRE_ASSEMBLED, 16);
        seedProduct("DN-003", "Đèn thả bàn ăn 3 bóng thủy tinh hổ phách", 2590000L, FurnitureCategory.LAMP,
                "Hợp kim đồng, chao thủy tinh", 95, 22, 110, "Hổ phách - Vàng đồng",
                BusinessStatus.ACTIVE, AssemblyType.SELF_ASSEMBLY, 7);
        seedProduct("DN-004", "Đèn đọc sách kẹp bàn cần gập kim loại", 540000L, FurnitureCategory.LAMP,
                "Hợp kim nhôm sơn tĩnh điện", 18, 16, 65, "Đen nhám",
                BusinessStatus.ACTIVE, AssemblyType.PRE_ASSEMBLED, 2); // Ton kho thap (demo thieu hang)
    }

    private void seedProduct(String productCode,
                             String name,
                             long priceVnd,
                             FurnitureCategory category,
                             String material,
                             int lengthCm,
                             int widthCm,
                             int heightCm,
                             String color,
                             BusinessStatus status,
                             AssemblyType assembly,
                             int initialStock) {
        if (productService.findByProductCode(productCode).isPresent()) {
            return;
        }

        FurnitureProduct product = new FurnitureProduct(
                productCode,
                name,
                FurnitureProduct.vnd(priceVnd),
                category,
                material,
                lengthCm,
                widthCm,
                heightCm,
                color,
                status,
                assembly
        );
        FurnitureProduct saved = productService.saveProduct(product);

        if (initialStock > 0) {
            inventory.findByProduct(saved).ifPresent(item -> {
                item.increaseQuantity(Quantity.of(initialStock));
                inventory.save(item);
            });
        }

        LOG.info("Da khoi tao san pham mau '{}' ({}) - trang thai {} - ton kho {}",
                saved.getProductCode(), saved.getName(), saved.getBusinessStatus(), initialStock);
    }
}
