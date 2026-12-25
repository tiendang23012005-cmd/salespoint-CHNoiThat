package vn.edu.qnu.furniture.catalog;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

import javax.money.MonetaryAmount;

import org.salespointframework.catalog.Catalog;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Dich vu nghiep vu quan ly danh muc san pham noi that (FR-03, FR-04, BR-02, BR-11, BR-12).
 *
 * <p>Chua toan bo logic nghiep vu va kiem tra hop le; Controller chi dieu phoi (NFR-05).</p>
 */
@Service
public class ProductService {

    private static final Pattern PRODUCT_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{1,32}$");
    private static final Comparator<FurnitureProduct> CODE_ORDER =
            Comparator.comparing(FurnitureProduct::getProductCode, String.CASE_INSENSITIVE_ORDER);

    private final Catalog<FurnitureProduct> catalog;
    private final UniqueInventory<UniqueInventoryItem> inventory;

    public ProductService(Catalog<FurnitureProduct> catalog,
                          UniqueInventory<UniqueInventoryItem> inventory) {
        this.catalog = catalog;
        this.inventory = inventory;
    }

    /**
     * Lay danh sach san pham theo vai tro (FR-03, BR-02).
     * Nhan vien chi thay san pham dang kinh doanh (ACTIVE); Quan ly thay tat ca san pham.
     */
    @Transactional(readOnly = true)
    public List<FurnitureProduct> findAllForRole(boolean isManager) {
        return catalog.findAll().stream()
                .filter(product -> isManager || product.isActive())
                .sorted(CODE_ORDER)
                .toList();
    }

    /**
     * Tim kiem san pham theo ten hoac ma san pham ket hop loc vai tro (FR-03, BR-02).
     */
    @Transactional(readOnly = true)
    public List<FurnitureProduct> searchByNameOrCode(String keyword, boolean isManager) {
        List<FurnitureProduct> visibleProducts = findAllForRole(isManager);
        if (keyword == null || keyword.isBlank()) {
            return visibleProducts;
        }
        String normalized = keyword.trim().toLowerCase(Locale.ROOT);
        return visibleProducts.stream()
                .filter(product -> containsIgnoreCase(product.getName(), normalized)
                        || containsIgnoreCase(product.getProductCode(), normalized))
                .toList();
    }

    /**
     * Tim kiem san pham theo ten/ma va danh muc tuy chon, ap dung quy tac BR-02 theo vai tro.
     */
    @Transactional(readOnly = true)
    public List<FurnitureProduct> searchProducts(String keyword,
                                                 FurnitureCategory category,
                                                 boolean isManager) {
        List<FurnitureProduct> matched = searchByNameOrCode(keyword, isManager);
        if (category == null) {
            return matched;
        }
        return matched.stream()
                .filter(product -> product.getFurnitureCategory() == category)
                .toList();
    }

    /**
     * Tra cuu chi tiet san pham theo ProductIdentifier (dung cho Quan ly va noi bo).
     */
    @Transactional(readOnly = true)
    public Optional<FurnitureProduct> findById(ProductIdentifier id) {
        if (id == null) {
            return Optional.empty();
        }
        return catalog.findById(id);
    }

    /**
     * Tra cuu chi tiet san pham theo vai tro (FR-03, BR-02).
     * Neu la nhan vien va san pham da ngung kinh doanh (DISCONTINUED), tra ve rong.
     */
    @Transactional(readOnly = true)
    public Optional<FurnitureProduct> findByIdForRole(ProductIdentifier id, boolean isManager) {
        return findById(id).filter(product -> isManager || product.isActive());
    }

    /**
     * Tra cuu san pham theo ma kinh doanh (khong phan biet hoa thuong, BR-12).
     */
    @Transactional(readOnly = true)
    public Optional<FurnitureProduct> findByProductCode(String productCode) {
        String normalizedCode = FurnitureProduct.normalizeCode(productCode);
        if (normalizedCode.isEmpty()) {
            return Optional.empty();
        }
        return catalog.findAll().stream()
                .filter(product -> normalizedCode.equalsIgnoreCase(product.getProductCode()))
                .findFirst();
    }

    /**
     * Luu san pham noi that sau khi kiem tra rang buoc du lieu (BR-11) va ma duy nhat (BR-12).
     * Khi them moi, tu dong tao ban ghi ton kho voi so luong 0 bang UniqueInventory cua Salespoint.
     */
    @Transactional
    public FurnitureProduct saveProduct(FurnitureProduct product) {
        if (product == null) {
            throw new IllegalArgumentException("Thông tin sản phẩm không được để trống.");
        }

        // BR-11: Kiem tra hop le ten, gia VND > 0, kich thuoc > 0, chat lieu, mau sac, danh muc, lap rap
        validateProductFields(product);

        // BR-12: Kiem tra ma san pham duy nhat
        String normalizedCode = FurnitureProduct.normalizeCode(product.getProductCode());
        product.setProductCode(normalizedCode);
        ensureUniqueProductCode(normalizedCode, product.getId());

        // Dong bo nhan danh muc vao categories cua Salespoint
        product.setFurnitureCategory(product.getFurnitureCategory());

        FurnitureProduct saved = catalog.save(product);

        // Tu dong khoi tao ton kho 0 neu san pham chua co ban ghi UniqueInventoryItem
        if (inventory.findByProduct(saved).isEmpty()) {
            inventory.save(new UniqueInventoryItem(saved, Quantity.of(0)));
        }

        return saved;
    }

    /**
     * Them moi san pham tu bieu mau Quan ly (FR-04, BR-11, BR-12).
     * Tu dong khoi tao trang thai ACTIVE va ton kho bang 0.
     */
    @Transactional
    public FurnitureProduct createProduct(ProductForm form) {
        validateFormNotNull(form);
        validateFormValues(form, true);

        FurnitureProduct product = new FurnitureProduct(
                form.getProductCode(),
                form.getName().trim(),
                FurnitureProduct.vnd(form.getPriceVnd()),
                form.getFurnitureCategory(),
                form.getMaterial().trim(),
                form.getLengthCm(),
                form.getWidthCm(),
                form.getHeightCm(),
                form.getColor().trim(),
                BusinessStatus.ACTIVE,
                form.getAssembly()
        );
        return saveProduct(product);
    }

    /**
     * Cap nhat thong tin san pham hien co (FR-04, BR-11).
     * Giu co dinh ma san pham (productCode) de tranh sai lech tra cuu va doi chieu don hang.
     */
    @Transactional
    public FurnitureProduct updateProduct(ProductIdentifier id, ProductForm form) {
        validateFormNotNull(form);
        FurnitureProduct existing = findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm cần cập nhật."));

        validateFormValues(form, false);

        existing.setName(form.getName().trim());
        existing.setPrice(FurnitureProduct.vnd(form.getPriceVnd()));
        existing.setFurnitureCategory(form.getFurnitureCategory());
        existing.setMaterial(form.getMaterial().trim());
        existing.setLengthCm(form.getLengthCm());
        existing.setWidthCm(form.getWidthCm());
        existing.setHeightCm(form.getHeightCm());
        existing.setColor(form.getColor().trim());
        existing.setAssembly(form.getAssembly());

        // Kiem tra lai toan bo rang buoc BR-11 truoc khi luu
        validateProductFields(existing);
        return catalog.save(existing);
    }

    /**
     * Doi trang thai kinh doanh cua san pham: ngung kinh doanh (xoa mem, GD-09) hoac mo kinh doanh lai (BR-02, FR-04).
     */
    @Transactional
    public void changeStatus(ProductIdentifier id, BusinessStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Trạng thái kinh doanh không hợp lệ.");
        }
        FurnitureProduct product = findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm."));
        product.setBusinessStatus(status);
        catalog.save(product);
    }

    /**
     * Lay so luong ton kho hien tai (chi doc) cua mot san pham tu UniqueInventory cua Salespoint.
     */
    @Transactional(readOnly = true)
    public long getStockQuantity(FurnitureProduct product) {
        if (product == null) {
            return 0L;
        }
        return inventory.findByProduct(product)
                .map(item -> item.getQuantity().getAmount().longValue())
                .orElse(0L);
    }

    /**
     * Tao bang anh xa ProductIdentifier (chuoi) -> so luong ton kho hien tai de hien thi tren giao dien.
     */
    @Transactional(readOnly = true)
    public Map<String, Long> getStockMap(List<FurnitureProduct> products) {
        Map<String, Long> stockMap = new HashMap<>();
        if (products == null || products.isEmpty()) {
            return stockMap;
        }
        for (FurnitureProduct product : products) {
            if (product.getId() != null) {
                stockMap.put(product.getId().toString(), getStockQuantity(product));
            }
        }
        return stockMap;
    }

    /**
     * Kiem tra du lieu nghiep vu bat buoc theo BR-11 (ten, gia > 0, kich thuoc > 0, chat lieu, mau sac, danh muc, lap rap).
     */
    private void validateProductFields(FurnitureProduct product) {
        String code = FurnitureProduct.normalizeCode(product.getProductCode());
        if (code.isEmpty() || !PRODUCT_CODE_PATTERN.matcher(code).matches()) {
            throw new IllegalArgumentException(
                    "Mã sản phẩm không hợp lệ (chỉ gồm chữ cái, số, '-' hoặc '_', tối đa 32 ký tự)."
            );
        }
        if (product.getName() == null || product.getName().isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống.");
        }
        MonetaryAmount price = product.getPrice();
        if (price == null || !price.isPositive() || price.getNumber().longValue() <= 0) {
            throw new IllegalArgumentException("Giá bán phải là số nguyên dương lớn hơn 0 (VNĐ).");
        }
        if (product.getFurnitureCategory() == null) {
            throw new IllegalArgumentException("Danh mục sản phẩm không được để trống.");
        }
        if (product.getMaterial() == null || product.getMaterial().isBlank()) {
            throw new IllegalArgumentException("Chất liệu không được để trống.");
        }
        if (product.getLengthCm() <= 0 || product.getWidthCm() <= 0 || product.getHeightCm() <= 0) {
            throw new IllegalArgumentException("Kích thước dài, rộng, cao phải là số nguyên lớn hơn 0 (cm).");
        }
        if (product.getColor() == null || product.getColor().isBlank()) {
            throw new IllegalArgumentException("Màu sắc không được để trống.");
        }
        if (product.getAssembly() == null) {
            throw new IllegalArgumentException("Hình thức lắp ráp không được để trống.");
        }
    }

    /**
     * Kiem tra ma san pham duy nhat theo BR-12 (GD-06).
     */
    private void ensureUniqueProductCode(String normalizedCode, ProductIdentifier currentId) {
        boolean duplicated = catalog.findAll().stream()
                .anyMatch(existing -> normalizedCode.equalsIgnoreCase(existing.getProductCode())
                        && (currentId == null || !currentId.equals(existing.getId())));
        if (duplicated) {
            throw new IllegalArgumentException("Mã sản phẩm '" + normalizedCode + "' đã tồn tại trong hệ thống.");
        }
    }

    private void validateFormNotNull(ProductForm form) {
        if (form == null) {
            throw new IllegalArgumentException("Dữ liệu sản phẩm không được để trống.");
        }
    }

    private void validateFormValues(ProductForm form, boolean validateCode) {
        if (validateCode) {
            String code = FurnitureProduct.normalizeCode(form.getProductCode());
            if (code.isEmpty() || !PRODUCT_CODE_PATTERN.matcher(code).matches()) {
                throw new IllegalArgumentException(
                        "Mã sản phẩm không hợp lệ (chỉ gồm chữ cái, số, '-' hoặc '_', tối đa 32 ký tự)."
                );
            }
        }
        if (form.getName() == null || form.getName().isBlank()) {
            throw new IllegalArgumentException("Tên sản phẩm không được để trống.");
        }
        if (form.getPriceVnd() == null || form.getPriceVnd() <= 0) {
            throw new IllegalArgumentException("Giá bán phải là số nguyên dương lớn hơn 0 (VNĐ).");
        }
        if (form.getFurnitureCategory() == null) {
            throw new IllegalArgumentException("Danh mục sản phẩm không được để trống.");
        }
        if (form.getMaterial() == null || form.getMaterial().isBlank()) {
            throw new IllegalArgumentException("Chất liệu không được để trống.");
        }
        if (form.getLengthCm() == null || form.getLengthCm() <= 0
                || form.getWidthCm() == null || form.getWidthCm() <= 0
                || form.getHeightCm() == null || form.getHeightCm() <= 0) {
            throw new IllegalArgumentException("Kích thước dài, rộng, cao phải là số nguyên lớn hơn 0 (cm).");
        }
        if (form.getColor() == null || form.getColor().isBlank()) {
            throw new IllegalArgumentException("Màu sắc không được để trống.");
        }
        if (form.getAssembly() == null) {
            throw new IllegalArgumentException("Hình thức lắp ráp không được để trống.");
        }
    }

    private boolean containsIgnoreCase(String source, String normalizedKeyword) {
        return source != null && source.toLowerCase(Locale.ROOT).contains(normalizedKeyword);
    }
}

