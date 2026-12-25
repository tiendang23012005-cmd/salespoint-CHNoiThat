package vn.edu.qnu.furniture.catalog;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Bieu mau du lieu cho chuc nang them moi va cap nhat san pham noi that (FR-04, BR-11, BR-12).
 */
public class ProductForm {

    @NotBlank(message = "Mã sản phẩm không được để trống.")
    @Size(max = 32, message = "Mã sản phẩm tối đa 32 ký tự.")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Mã sản phẩm chỉ gồm chữ cái, số, dấu gạch ngang hoặc gạch dưới (ví dụ: CH-001).")
    private String productCode;

    @NotBlank(message = "Tên sản phẩm không được để trống.")
    @Size(max = 150, message = "Tên sản phẩm tối đa 150 ký tự.")
    private String name;

    @NotNull(message = "Vui lòng chọn danh mục sản phẩm.")
    private FurnitureCategory furnitureCategory;

    @NotNull(message = "Giá bán không được để trống.")
    @Min(value = 1, message = "Giá bán phải là số nguyên dương lớn hơn 0 (VNĐ).")
    private Long priceVnd;

    @NotBlank(message = "Chất liệu không được để trống.")
    @Size(max = 120, message = "Chất liệu tối đa 120 ký tự.")
    private String material;

    @NotNull(message = "Chiều dài không được để trống.")
    @Min(value = 1, message = "Chiều dài phải là số nguyên lớn hơn 0 (cm).")
    private Integer lengthCm;

    @NotNull(message = "Chiều rộng không được để trống.")
    @Min(value = 1, message = "Chiều rộng phải là số nguyên lớn hơn 0 (cm).")
    private Integer widthCm;

    @NotNull(message = "Chiều cao không được để trống.")
    @Min(value = 1, message = "Chiều cao phải là số nguyên lớn hơn 0 (cm).")
    private Integer heightCm;

    @NotBlank(message = "Màu sắc không được để trống.")
    @Size(max = 80, message = "Màu sắc tối đa 80 ký tự.")
    private String color;

    @NotNull(message = "Vui lòng chọn hình thức lắp ráp.")
    private AssemblyType assembly;

    public static ProductForm fromProduct(FurnitureProduct product) {
        ProductForm form = new ProductForm();
        form.setProductCode(product.getProductCode());
        form.setName(product.getName());
        form.setFurnitureCategory(product.getFurnitureCategory());
        form.setPriceVnd(product.getPriceVnd());
        form.setMaterial(product.getMaterial());
        form.setLengthCm(product.getLengthCm());
        form.setWidthCm(product.getWidthCm());
        form.setHeightCm(product.getHeightCm());
        form.setColor(product.getColor());
        form.setAssembly(product.getAssembly());
        return form;
    }

    public String getProductCode() {
        return productCode;
    }

    public void setProductCode(String productCode) {
        this.productCode = productCode;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public FurnitureCategory getFurnitureCategory() {
        return furnitureCategory;
    }

    public void setFurnitureCategory(FurnitureCategory furnitureCategory) {
        this.furnitureCategory = furnitureCategory;
    }

    public Long getPriceVnd() {
        return priceVnd;
    }

    public void setPriceVnd(Long priceVnd) {
        this.priceVnd = priceVnd;
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material;
    }

    public Integer getLengthCm() {
        return lengthCm;
    }

    public void setLengthCm(Integer lengthCm) {
        this.lengthCm = lengthCm;
    }

    public Integer getWidthCm() {
        return widthCm;
    }

    public void setWidthCm(Integer widthCm) {
        this.widthCm = widthCm;
    }

    public Integer getHeightCm() {
        return heightCm;
    }

    public void setHeightCm(Integer heightCm) {
        this.heightCm = heightCm;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public AssemblyType getAssembly() {
        return assembly;
    }

    public void setAssembly(AssemblyType assembly) {
        this.assembly = assembly;
    }
}

