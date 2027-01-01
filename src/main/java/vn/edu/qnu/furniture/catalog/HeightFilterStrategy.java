package vn.edu.qnu.furniture.catalog;

/**
 * Strategy loc san pham theo chieu cao.
 */
public class HeightFilterStrategy implements ProductFilterStrategy {

    @Override
    public boolean matches(FurnitureProduct product, Integer min, Integer max) {
        int height = product.getHeightCm();

        return (min == null || height >= min)
                && (max == null || height <= max);
    }
}