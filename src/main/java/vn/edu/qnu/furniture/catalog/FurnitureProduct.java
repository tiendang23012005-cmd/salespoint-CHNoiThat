package vn.edu.qnu.furniture.catalog;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

import javax.money.CurrencyUnit;
import javax.money.Monetary;
import javax.money.MonetaryAmount;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

import org.javamoney.moneta.Money;
import org.salespointframework.catalog.Product;
import org.salespointframework.quantity.Metric;

/**
 * Thuc the san pham noi that ke thua Product cua Salespoint 10.1.0 (docs/class-glossary.md muc 1, 2).
 *
 * <p>Giu nguyen khoa chinh JPA {@link ProductIdentifier} (UUID) cua Salespoint de tuong thich
 * voi Catalog, UniqueInventory, Cart, OrderLine; bo sung {@code productCode} duy nhat (BR-12)
 * luu ma kinh doanh (vi du: CH-001, TB-001, KE-001, DN-001).</p>
 */
@Entity
public class FurnitureProduct extends Product {

    public static final CurrencyUnit VND = Monetary.getCurrency("VND");

    @Column(name = "product_code", nullable = false, unique = true, length = 32)
    private String productCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "furniture_category", nullable = false, length = 32)
    private FurnitureCategory furnitureCategory;

    @Column(nullable = false, length = 120)
    private String material;

    @Column(name = "length_cm", nullable = false)
    private int lengthCm;

    @Column(name = "width_cm", nullable = false)
    private int widthCm;

    @Column(name = "height_cm", nullable = false)
    private int heightCm;

    @Column(nullable = false, length = 80)
    private String color;

    @Enumerated(EnumType.STRING)
    @Column(name = "business_status", nullable = false, length = 32)
    private BusinessStatus businessStatus = BusinessStatus.ACTIVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private AssemblyType assembly;

    @SuppressWarnings("deprecation")
    protected FurnitureProduct() {
        super();
    }

    public FurnitureProduct(String productCode,
                            String name,
                            MonetaryAmount price,
                            FurnitureCategory furnitureCategory,
                            String material,
                            int lengthCm,
                            int widthCm,
                            int heightCm,
                            String color,
                            AssemblyType assembly) {
        this(productCode, name, price, furnitureCategory, material, lengthCm, widthCm, heightCm,
                color, BusinessStatus.ACTIVE, assembly);
    }

    public FurnitureProduct(String productCode,
                            String name,
                            MonetaryAmount price,
                            FurnitureCategory furnitureCategory,
                            String material,
                            int lengthCm,
                            int widthCm,
                            int heightCm,
                            String color,
                            BusinessStatus businessStatus,
                            AssemblyType assembly) {
        super(name, price, Metric.UNIT);
        this.productCode = normalizeCode(productCode);
        this.material = material == null ? null : material.trim();
        this.lengthCm = lengthCm;
        this.widthCm = widthCm;
        this.heightCm = heightCm;
        this.color = color == null ? null : color.trim();
        this.businessStatus = businessStatus == null ? BusinessStatus.ACTIVE : businessStatus;
        this.assembly = assembly;
        setFurnitureCategory(furnitureCategory);
    }

    /**
     * Ham tien ich tao tien VND dung chung giua cac luot (GD-07: so nguyen duong, da gom thue).
     */
    public static MonetaryAmount vnd(long amount) {
        return Money.of(amount, VND);
    }

    /**
     * Chuyen doi gia tri MonetaryAmount sang so nguyen VND.
     */
    public static long toVndAmount(MonetaryAmount amount) {
        if (amount == null) {
            return 0L;
        }
        return amount.getNumber().longValue();
    }

    /**
     * Dinh dang so tien VND theo kieu Viet Nam (vi du: 1.250.000 ₫).
     */
    public static String formatVnd(MonetaryAmount amount) {
        return formatVnd(toVndAmount(amount));
    }

    /**
     * Dinh dang so nguyen VND theo kieu Viet Nam (vi du: 1.250.000 ₫).
     */
    public static String formatVnd(long amount) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.ROOT);
        symbols.setGroupingSeparator('.');
        DecimalFormat formatter = new DecimalFormat("#,###", symbols);
        return formatter.format(amount) + " ₫";
    }

    /**
     * Chuan hoa ma san pham: bo khoang trang dau/cuoi va in hoa (BR-12).
     */
    public static String normalizeCode(String rawCode) {
        return rawCode == null ? "" : rawCode.trim().toUpperCase(Locale.ROOT);
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = normalizeCode(productCode);
    }

    public FurnitureCategory getFurnitureCategory() {
        return furnitureCategory;
    }

    /**
     * Cap nhat danh muc va dong bo nhan danh muc vao {@code categories} cua Salespoint.
     */
    public void setFurnitureCategory(FurnitureCategory furnitureCategory) {
        if (this.furnitureCategory != null) {
            removeCategory(this.furnitureCategory.getDisplayName());
        }
        this.furnitureCategory = furnitureCategory;
        if (furnitureCategory != null) {
            addCategory(furnitureCategory.getDisplayName());
        }
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material == null ? null : material.trim();
    }

    public int getLengthCm() {
        return lengthCm;
    }

    public void setLengthCm(int lengthCm) {
        this.lengthCm = lengthCm;
    }

    public int getWidthCm() {
        return widthCm;
    }

    public void setWidthCm(int widthCm) {
        this.widthCm = widthCm;
    }

    public int getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(int heightCm) {
        this.heightCm = heightCm;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color == null ? null : color.trim();
    }

    public BusinessStatus getBusinessStatus() {
        return businessStatus;
    }

    public void setBusinessStatus(BusinessStatus businessStatus) {
        this.businessStatus = businessStatus == null ? BusinessStatus.ACTIVE : businessStatus;
    }

    public AssemblyType getAssembly() {
        return assembly;
    }

    public void setAssembly(AssemblyType assembly) {
        this.assembly = assembly;
    }

    public boolean isActive() {
        return this.businessStatus == BusinessStatus.ACTIVE;
    }

    public boolean isDiscontinued() {
        return this.businessStatus == BusinessStatus.DISCONTINUED;
    }

    public long getPriceVnd() {
        return toVndAmount(getPrice());
    }

    public String getFormattedPrice() {
        return formatVnd(getPrice());
    }

    public String getDimensionsText() {
        return lengthCm + " × " + widthCm + " × " + heightCm + " cm";
    }
}

