package vn.edu.qnu.furniture.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:test-furniture-dimension-filter;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class ProductDimensionFilterTests {

    @Autowired
    private ProductService productService;

    /**
     * TC EX04-01:
     * Loc chieu dai voi khoang co ca gioi han duoi va tren.
     */
    @Test
    void tc01_filtersProductsByLengthRange() {
        FurnitureProduct product =
                productService.findByProductCode("CH-001").orElseThrow();

        int length = product.getLengthCm();

        List<FurnitureProduct> result =
                productService.searchProducts(
                        null,
                        null,
                        false,
                        length,
                        length,
                        null,
                        null,
                        null,
                        null
                );

        assertThat(result)
                .extracting(FurnitureProduct::getProductCode)
                .contains("CH-001");

        assertThat(result)
                .allMatch(item ->
                        item.getLengthCm() == length
                );
    }

    /**
     * TC EX04-02:
     * Loc chieu rong voi gioi han duoi.
     */
    @Test
    void tc02_filtersProductsByMinimumWidth() {
        FurnitureProduct product =
                productService.findByProductCode("CH-001").orElseThrow();

        int minWidth = product.getWidthCm();

        List<FurnitureProduct> result =
                productService.searchProducts(
                        null,
                        null,
                        false,
                        null,
                        null,
                        minWidth,
                        null,
                        null,
                        null
                );

        assertThat(result)
                .isNotEmpty()
                .allMatch(item ->
                        item.getWidthCm() >= minWidth
                );
    }

    /**
     * TC EX04-03:
     * Loc chieu cao voi gioi han tren.
     */
    @Test
    void tc03_filtersProductsByMaximumHeight() {
        FurnitureProduct product =
                productService.findByProductCode("CH-001").orElseThrow();

        int maxHeight = product.getHeightCm();

        List<FurnitureProduct> result =
                productService.searchProducts(
                        null,
                        null,
                        false,
                        null,
                        null,
                        null,
                        null,
                        null,
                        maxHeight
                );

        assertThat(result)
                .isNotEmpty()
                .allMatch(item ->
                        item.getHeightCm() <= maxHeight
                );
    }

    /**
     * TC EX04-04:
     * Ket hop loc ca ba chieu kich thuoc.
     */
    @Test
    void tc04_combinesLengthWidthAndHeightFilters() {
        FurnitureProduct product =
                productService.findByProductCode("CH-001").orElseThrow();

        List<FurnitureProduct> result =
                productService.searchProducts(
                        null,
                        null,
                        false,
                        product.getLengthCm(),
                        product.getLengthCm(),
                        product.getWidthCm(),
                        product.getWidthCm(),
                        product.getHeightCm(),
                        product.getHeightCm()
                );

        assertThat(result)
                .extracting(FurnitureProduct::getProductCode)
                .contains("CH-001");

        assertThat(result).allMatch(item ->
                item.getLengthCm() == product.getLengthCm()
                        && item.getWidthCm() == product.getWidthCm()
                        && item.getHeightCm() == product.getHeightCm()
        );
    }

    /**
     * TC EX04-05:
     * Ket hop tim kiem theo ma san pham va loc kich thuoc.
     */
    @Test
    void tc05_combinesKeywordSearchWithDimensionFilters() {
        FurnitureProduct product =
                productService.findByProductCode("CH-001").orElseThrow();

        List<FurnitureProduct> result =
                productService.searchProducts(
                        "CH-001",
                        null,
                        false,
                        product.getLengthCm(),
                        product.getLengthCm(),
                        null,
                        null,
                        null,
                        null
                );

        assertThat(result)
                .hasSize(1)
                .extracting(FurnitureProduct::getProductCode)
                .containsExactly("CH-001");
    }

    /**
     * TC EX04-06:
     * Tu choi khoang kich thuoc khong hop le.
     */
    @Test
    void tc06_rejectsInvalidDimensionRange() {
        assertThatThrownBy(() ->
                productService.searchProducts(
                        null,
                        null,
                        false,
                        100,
                        50,
                        null,
                        null,
                        null,
                        null
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("chiều dài");

        assertThatThrownBy(() ->
                productService.searchProducts(
                        null,
                        null,
                        false,
                        -1,
                        null,
                        null,
                        null,
                        null,
                        null
                )
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("không được nhỏ hơn 0");
    }
}