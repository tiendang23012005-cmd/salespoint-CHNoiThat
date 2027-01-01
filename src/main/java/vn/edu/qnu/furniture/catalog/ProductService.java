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
 * Dich vu nghiep vu quan ly danh muc san pham noi that.
 */
@Service
public class ProductService {

    private static final Pattern PRODUCT_CODE_PATTERN =
            Pattern.compile("^[A-Za-z0-9_-]{1,32}$");

    private static final Comparator<FurnitureProduct> CODE_ORDER =
            Comparator.comparing(
                    FurnitureProduct::getProductCode,
                    String.CASE_INSENSITIVE_ORDER
            );

    /*
     * Danh sach cac Strategy loc kich thuoc.
     * Moi Strategy xu ly mot tieu chi rieng biet.
     */
    private static final List<ProductFilterStrategy> DIMENSION_FILTERS = List.of(
            new LengthFilterStrategy(),
            new WidthFilterStrategy(),
            new HeightFilterStrategy()
    );

    private final Catalog<FurnitureProduct> catalog;
    private final UniqueInventory<UniqueInventoryItem> inventory;

    public ProductService(Catalog<FurnitureProduct> catalog,
                          UniqueInventory<UniqueInventoryItem> inventory) {
        this.catalog = catalog;
        this.inventory = inventory;
    }

    /**
     * Lay danh sach san pham theo vai tro.
     */
    @Transactional(readOnly = true)
    public List<FurnitureProduct> findAllForRole(boolean isManager) {
        return catalog.findAll().stream()
                .filter(product -> isManager || product.isActive())
                .sorted(CODE_ORDER)
                .toList();
    }

    /**
     * Tim kiem san pham theo ten hoac ma san pham.
     */
    @Transactional(readOnly = true)
    public List<FurnitureProduct> searchByNameOrCode(
            String keyword,
            boolean isManager) {

        List<FurnitureProduct> visibleProducts = findAllForRole(isManager);

        if (keyword == null || keyword.isBlank()) {
            return visibleProducts;
        }

        String normalized = keyword.trim().toLowerCase(Locale.ROOT);

        return visibleProducts.stream()
                .filter(product ->
                        containsIgnoreCase(product.getName(), normalized)
                                || containsIgnoreCase(
                                product.getProductCode(),
                                normalized
                        )
                )
                .toList();
    }

    /**
     * Tim kiem san pham theo ten/ma va danh muc.
     * Giu nguyen phuong thuc cu de khong anh huong cac chuc nang hien tai.
     */
    @Transactional(readOnly = true)
    public List<FurnitureProduct> searchProducts(
            String keyword,
            FurnitureCategory category,
            boolean isManager) {

        List<FurnitureProduct> matched =
                searchByNameOrCode(keyword, isManager);

        if (category == null) {
            return matched;
        }

        return matched.stream()
                .filter(product ->
                        product.getFurnitureCategory() == category
                )
                .toList();
    }

    /**
     * EX-04: Tim kiem san pham ket hop ten/ma, danh muc va kich thuoc.
     *
     * Cac khoang kich thuoc co the bo trong.
     * Neu nhap ca min va max thi min phai nho hon hoac bang max.
     * Cac dieu kien duoc ket hop theo phep AND.
     */
    @Transactional(readOnly = true)
    public List<FurnitureProduct> searchProducts(
            String keyword,
            FurnitureCategory category,
            boolean isManager,
            Integer minLength,
            Integer maxLength,
            Integer minWidth,
            Integer maxWidth,
            Integer minHeight,
            Integer maxHeight) {

        validateDimensionRange("chiều dài", minLength, maxLength);
        validateDimensionRange("chiều rộng", minWidth, maxWidth);
        validateDimensionRange("chiều cao", minHeight, maxHeight);

        List<FurnitureProduct> matched =
                searchProducts(keyword, category, isManager);

        return matched.stream()
                .filter(product -> DIMENSION_FILTERS.get(0)
                        .matches(product, minLength, maxLength))
                .filter(product -> DIMENSION_FILTERS.get(1)
                        .matches(product, minWidth, maxWidth))
                .filter(product -> DIMENSION_FILTERS.get(2)
                        .matches(product, minHeight, maxHeight))
                .toList();
    }

    /**
     * Kiem tra khoang kich thuoc hop le.
     */
    private void validateDimensionRange(
            String dimensionName,
            Integer min,
            Integer max) {

        if (min != null && min < 0) {
            throw new IllegalArgumentException(
                    "Giới hạn dưới của " + dimensionName
                            + " không được nhỏ hơn 0 cm."
            );
        }

        if (max != null && max < 0) {
            throw new IllegalArgumentException(
                    "Giới hạn trên của " + dimensionName
                            + " không được nhỏ hơn 0 cm."
            );
        }

        if (min != null && max != null && min > max) {
            throw new IllegalArgumentException(
                    "Giới hạn dưới của " + dimensionName
                            + " không được lớn hơn giới hạn trên."
            );
        }
    }

    /**
     * Tra cuu chi tiet san pham theo ProductIdentifier.
     */
    @Transactional(readOnly = true)
    public Optional<FurnitureProduct> findById(ProductIdentifier id) {
        if (id == null) {
            return Optional.empty();
        }

        return catalog.findById(id);
    }

    /**
     * Tra cuu chi tiet san pham theo vai tro.
     */
    @Transactional(readOnly = true)
    public Optional<FurnitureProduct> findByIdForRole(
            ProductIdentifier id,
            boolean isManager) {

        return findById(id)
                .filter(product -> isManager || product.isActive());
    }

    /**
     * Tra cuu san pham theo ma kinh doanh.
     */
    @Transactional(readOnly = true)
    public Optional<FurnitureProduct> findByProductCode(
            String productCode) {

        String normalizedCode =
                FurnitureProduct.normalizeCode(productCode);

        if (normalizedCode.isEmpty()) {
            return Optional.empty();
        }

        return catalog.findAll().stream()
                .filter(product ->
                        normalizedCode.equalsIgnoreCase(
                                product.getProductCode()
                        )
                )
                .findFirst();
    }

    /**
     * Luu san pham sau khi kiem tra rang buoc du lieu.
     */
    @Transactional
    public FurnitureProduct saveProduct(FurnitureProduct product) {
        if (product == null) {
            throw new IllegalArgumentException(
                    "Thông tin sản phẩm không được để trống."
            );
        }

        validateProductFields(product);

        String normalizedCode =
                FurnitureProduct.normalizeCode(product.getProductCode());

        product.setProductCode(normalizedCode);
        ensureUniqueProductCode(normalizedCode, product.getId());

        product.setFurnitureCategory(product.getFurnitureCategory());

        FurnitureProduct saved = catalog.save(product);

        if (inventory.findByProduct(saved).isEmpty()) {
            inventory.save(
                    new UniqueInventoryItem(saved, Quantity.of(0))
            );
        }

        return saved;
    }

    /**
     * Them moi san pham tu bieu mau Quan ly.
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
     * Cap nhat thong tin san pham hien co.
     */
    @Transactional
    public FurnitureProduct updateProduct(
            ProductIdentifier id,
            ProductForm form) {

        validateFormNotNull(form);

        FurnitureProduct existing = findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy sản phẩm cần cập nhật."
                ));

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

        validateProductFields(existing);

        return catalog.save(existing);
    }

    /**
     * Doi trang thai kinh doanh cua san pham.
     */
    @Transactional
    public void changeStatus(
            ProductIdentifier id,
            BusinessStatus status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Trạng thái kinh doanh không hợp lệ."
            );
        }

        FurnitureProduct product = findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy sản phẩm."
                ));

        product.setBusinessStatus(status);
        catalog.save(product);
    }

    /**
     * Lay so luong ton kho hien tai.
     */
    @Transactional(readOnly = true)
    public long getStockQuantity(FurnitureProduct product) {
        if (product == null) {
            return 0L;
        }

        return inventory.findByProduct(product)
                .map(item ->
                        item.getQuantity().getAmount().longValue()
                )
                .orElse(0L);
    }

    /**
     * Tao bang anh xa ProductIdentifier -> so luong ton kho.
     */
    @Transactional(readOnly = true)
    public Map<String, Long> getStockMap(
            List<FurnitureProduct> products) {

        Map<String, Long> stockMap = new HashMap<>();

        if (products == null || products.isEmpty()) {
            return stockMap;
        }

        for (FurnitureProduct product : products) {
            if (product.getId() != null) {
                stockMap.put(
                        product.getId().toString(),
                        getStockQuantity(product)
                );
            }
        }

        return stockMap;
    }

    /**
     * Kiem tra du lieu nghiep vu bat buoc.
     */
    private void validateProductFields(FurnitureProduct product) {
        String code =
                FurnitureProduct.normalizeCode(product.getProductCode());

        if (code.isEmpty()
                || !PRODUCT_CODE_PATTERN.matcher(code).matches()) {

            throw new IllegalArgumentException(
                    "Mã sản phẩm không hợp lệ (chỉ gồm chữ cái, số, '-' hoặc '_', tối đa 32 ký tự)."
            );
        }

        if (product.getName() == null
                || product.getName().isBlank()) {

            throw new IllegalArgumentException(
                    "Tên sản phẩm không được để trống."
            );
        }

        MonetaryAmount price = product.getPrice();

        if (price == null
                || !price.isPositive()
                || price.getNumber().longValue() <= 0) {

            throw new IllegalArgumentException(
                    "Giá bán phải là số nguyên dương lớn hơn 0 (VNĐ)."
            );
        }

        if (product.getFurnitureCategory() == null) {
            throw new IllegalArgumentException(
                    "Danh mục sản phẩm không được để trống."
            );
        }

        if (product.getMaterial() == null
                || product.getMaterial().isBlank()) {

            throw new IllegalArgumentException(
                    "Chất liệu không được để trống."
            );
        }

        if (product.getLengthCm() <= 0
                || product.getWidthCm() <= 0
                || product.getHeightCm() <= 0) {

            throw new IllegalArgumentException(
                    "Kích thước dài, rộng, cao phải là số nguyên lớn hơn 0 (cm)."
            );
        }

        if (product.getColor() == null
                || product.getColor().isBlank()) {

            throw new IllegalArgumentException(
                    "Màu sắc không được để trống."
            );
        }

        if (product.getAssembly() == null) {
            throw new IllegalArgumentException(
                    "Hình thức lắp ráp không được để trống."
            );
        }
    }

    /**
     * Kiem tra ma san pham duy nhat.
     */
    private void ensureUniqueProductCode(
            String normalizedCode,
            ProductIdentifier currentId) {

        boolean duplicated = catalog.findAll().stream()
                .anyMatch(existing ->
                        normalizedCode.equalsIgnoreCase(
                                existing.getProductCode()
                        )
                                && (currentId == null
                                || !currentId.equals(existing.getId()))
                );

        if (duplicated) {
            throw new IllegalArgumentException(
                    "Mã sản phẩm '" + normalizedCode
                            + "' đã tồn tại trong hệ thống."
            );
        }
    }

    private void validateFormNotNull(ProductForm form) {
        if (form == null) {
            throw new IllegalArgumentException(
                    "Dữ liệu sản phẩm không được để trống."
            );
        }
    }

    private void validateFormValues(
            ProductForm form,
            boolean validateCode) {

        if (validateCode) {
            String code =
                    FurnitureProduct.normalizeCode(form.getProductCode());

            if (code.isEmpty()
                    || !PRODUCT_CODE_PATTERN.matcher(code).matches()) {

                throw new IllegalArgumentException(
                        "Mã sản phẩm không hợp lệ (chỉ gồm chữ cái, số, '-' hoặc '_', tối đa 32 ký tự)."
                );
            }
        }

        if (form.getName() == null || form.getName().isBlank()) {
            throw new IllegalArgumentException(
                    "Tên sản phẩm không được để trống."
            );
        }

        if (form.getPriceVnd() == null || form.getPriceVnd() <= 0) {
            throw new IllegalArgumentException(
                    "Giá bán phải là số nguyên dương lớn hơn 0 (VNĐ)."
            );
        }

        if (form.getFurnitureCategory() == null) {
            throw new IllegalArgumentException(
                    "Danh mục sản phẩm không được để trống."
            );
        }

        if (form.getMaterial() == null || form.getMaterial().isBlank()) {
            throw new IllegalArgumentException(
                    "Chất liệu không được để trống."
            );
        }

        if (form.getLengthCm() == null || form.getLengthCm() <= 0
                || form.getWidthCm() == null || form.getWidthCm() <= 0
                || form.getHeightCm() == null || form.getHeightCm() <= 0) {

            throw new IllegalArgumentException(
                    "Kích thước dài, rộng, cao phải là số nguyên lớn hơn 0 (cm)."
            );
        }

        if (form.getColor() == null || form.getColor().isBlank()) {
            throw new IllegalArgumentException(
                    "Màu sắc không được để trống."
            );
        }

        if (form.getAssembly() == null) {
            throw new IllegalArgumentException(
                    "Hình thức lắp ráp không được để trống."
            );
        }
    }

    private boolean containsIgnoreCase(
            String source,
            String normalizedKeyword) {

        return source != null
                && source.toLowerCase(Locale.ROOT)
                .contains(normalizedKeyword);
    }
}