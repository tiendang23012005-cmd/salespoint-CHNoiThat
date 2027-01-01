package vn.edu.qnu.furniture.catalog;

/**
 * Strategy interface cho loc san pham theo mot chieu kich thuoc.
 */
public interface ProductFilterStrategy {

    /**
     * Kiem tra san pham co nam trong khoang kich thuoc hay khong.
     * Gia tri null nghia la khong gioi han dau khoang tuong ung.
     */
    boolean matches(FurnitureProduct product, Integer min, Integer max);
}