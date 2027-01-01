package vn.edu.qnu.furniture.catalog;

/**
 * Strategy loc san pham theo chieu dai.
 */
public class LengthFilterStrategy implements ProductFilterStrategy {

    @Override
    public boolean matches(FurnitureProduct product, Integer min, Integer max) {
        int length = product.getLengthCm();

        return (min == null || length >= min)
                && (max == null || length <= max);
    }
}