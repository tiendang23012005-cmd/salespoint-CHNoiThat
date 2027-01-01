package vn.edu.qnu.furniture.catalog;

/**
 * Strategy loc san pham theo chieu rong.
 */
public class WidthFilterStrategy implements ProductFilterStrategy {

    @Override
    public boolean matches(FurnitureProduct product, Integer min, Integer max) {
        int width = product.getWidthCm();

        return (min == null || width >= min)
                && (max == null || width <= max);
    }
}