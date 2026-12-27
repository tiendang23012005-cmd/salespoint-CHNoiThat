package vn.edu.qnu.furniture.sales;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import javax.money.MonetaryAmount;

import org.salespointframework.catalog.Product;
import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.quantity.Quantity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductService;

/**
 * Dich vu nghiep vu gio hang & tinh tien phia may chu (FR-07, FR-08, BR-01, BR-02, BR-04).
 *
 * <p>Su dung truc tiep {@link Cart} va {@link CartItem} cua Salespoint Framework 10.1.0,
 * khong tu viet lai cau truc gio hang.</p>
 */
@Service
public class CartService {

    /**
     * Khoa luu tru gio hang trong HttpSession, dung chung voi Luot 4 (CheckoutController).
     */
    public static final String CART_SESSION_KEY = "cart";

    /**
     * DTO hien thi dong gio hang an toan voi spring.jpa.open-in-view=false.
     */
    public record CartLineView(String itemId,
                               String productId,
                               String productCode,
                               String productName,
                               String categoryName,
                               String unitPriceFormatted,
                               int quantity,
                               String lineTotalFormatted,
                               long stockQuantity,
                               boolean exceedsStock,
                               boolean discontinued) {
    }

    private final ProductService productService;

    public CartService(ProductService productService) {
        this.productService = productService;
    }

    /**
     * Them san pham vao gio hang (cong don neu da ton tai trong gio) theo BR-01 va BR-02.
     *
     * @param cart     gio hang Salespoint trong phien nhan vien
     * @param product  san pham noi that can them
     * @param quantity so luong them (phai la so nguyen duong > 0 theo BR-01)
     */
    public void addItem(Cart cart, FurnitureProduct product, int quantity) {
        requireCart(cart);
        if (product == null) {
            throw new IllegalArgumentException("Không tìm thấy sản phẩm cần thêm vào giỏ hàng.");
        }

        // BR-01: So luong them vao gio phai la so nguyen duong (> 0)
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng thêm vào giỏ phải là số nguyên dương lớn hơn 0.");
        }

        // BR-02: Chi san pham dang kinh doanh (ACTIVE) moi duoc them vao gio hang
        if (!product.isActive()) {
            throw new IllegalArgumentException(
                    "Sản phẩm '" + product.getName() + "' đã ngừng kinh doanh, không thể thêm vào giỏ hàng."
            );
        }

        long currentQuantity = cart.getQuantity(product).getAmount().longValue();
        long newTotalQuantity = currentQuantity + (long) quantity;
        if (newTotalQuantity > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Tổng số lượng sản phẩm trong giỏ vượt quá giới hạn cho phép.");
        }

        // Salespoint 10.1.0: Cart.addOrUpdateItem se cong don so luong neu san pham da co trong gio
        cart.addOrUpdateItem(product, Quantity.of(quantity));
    }

    /**
     * Tra cuu san pham moi nhat tu CSDL va them vao gio hang (FR-07, BR-01, BR-02).
     */
    @Transactional(readOnly = true)
    public FurnitureProduct addItemByProductId(Cart cart, ProductIdentifier productId, int quantity) {
        requireCart(cart);
        if (productId == null) {
            throw new IllegalArgumentException("Sản phẩm không hợp lệ.");
        }
        FurnitureProduct product = productService.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm cần thêm vào giỏ hàng."));
        addItem(cart, product, quantity);
        return product;
    }

    /**
     * Cap nhat so luong moi cho mot dong trong gio hang (FR-07, BR-01, BR-02).
     *
     * <p>Luu y Salespoint 10.1.0: {@link Cart#addOrUpdateItem(Product, Quantity)} la thao tac cong don (delta),
     * nen can tinh do lech {@code delta = quantity - currentQuantity} de dat dung so luong moi va giu nguyen itemId.</p>
     */
    @Transactional(readOnly = true)
    public void updateQuantity(Cart cart, String itemId, int quantity) {
        requireCart(cart);
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("Dòng sản phẩm cần cập nhật không hợp lệ.");
        }

        // BR-01: So luong cap nhat phai la so nguyen duong (> 0)
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng cập nhật phải là số nguyên dương lớn hơn 0.");
        }

        CartItem item = cart.getItem(itemId.trim())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm cần cập nhật trong giỏ hàng."));

        // BR-02: Kiem tra lai trang thai kinh doanh moi nhat cua san pham
        Product rawProduct = item.getProduct();
        if (rawProduct instanceof FurnitureProduct furnitureProduct) {
            Optional<FurnitureProduct> latest = productService.findById(furnitureProduct.getId());
            if (latest.isPresent() && !latest.get().isActive()) {
                throw new IllegalArgumentException(
                        "Sản phẩm '" + latest.get().getName() + "' đã ngừng kinh doanh, không thể cập nhật số lượng."
                );
            }
            if (!furnitureProduct.isActive()) {
                throw new IllegalArgumentException(
                        "Sản phẩm '" + furnitureProduct.getName() + "' đã ngừng kinh doanh, không thể cập nhật số lượng."
                );
            }
        }

        long currentQuantity = item.getQuantity().getAmount().longValue();
        long delta = (long) quantity - currentQuantity;
        if (delta != 0L) {
            cart.addOrUpdateItem(rawProduct, Quantity.of(delta));
        }
    }

    /**
     * Xoa mot dong san pham khoi gio hang theo itemId (FR-07).
     */
    public void removeItem(Cart cart, String itemId) {
        requireCart(cart);
        if (itemId == null || itemId.isBlank()) {
            throw new IllegalArgumentException("Dòng sản phẩm cần xóa không hợp lệ.");
        }
        String trimmedId = itemId.trim();
        if (cart.getItem(trimmedId).isEmpty()) {
            throw new IllegalArgumentException("Không tìm thấy sản phẩm cần xóa trong giỏ hàng.");
        }
        cart.removeItem(trimmedId);
    }

    /**
     * Xoa toan bo cac dong trong gio hang (FR-07).
     */
    public void clear(Cart cart) {
        if (cart != null) {
            cart.clear();
        }
    }

    /**
     * Tinh thanh tien cua mot dong hang phia may chu: don gia x so luong (FR-08, BR-04).
     */
    public MonetaryAmount calculateLineTotal(CartItem item) {
        if (item == null || item.getProduct() == null || item.getProduct().getPrice() == null) {
            return FurnitureProduct.vnd(0);
        }
        return item.getProduct().getPrice().multiply(item.getQuantity().getAmount());
    }

    /**
     * Tinh tong tien gio hang hoan toan phia may chu bang VND (FR-08, BR-04).
     *
     * <p>Luu y Salespoint 10.1.0: {@link Cart#getPrice()} tra ve 0 EUR khi gio rong,
     * nen can tra ve {@code FurnitureProduct.vnd(0)} de giu nhat quan don vi VND.</p>
     */
    public MonetaryAmount calculateTotal(Cart cart) {
        if (cart == null || cart.isEmpty()) {
            return FurnitureProduct.vnd(0);
        }
        MonetaryAmount total = FurnitureProduct.vnd(0);
        for (CartItem item : cart) {
            total = total.add(calculateLineTotal(item));
        }
        return total;
    }

    /**
     * Dem tong so luong mon hang hien co trong gio (hien thi badge tren menu).
     */
    public int countTotalQuantity(Cart cart) {
        if (cart == null || cart.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (CartItem item : cart) {
            total += item.getQuantity().getAmount().intValue();
        }
        return total;
    }

    /**
     * Xay dung danh sach dong hien thi cho giao dien gio hang kem ton kho hien tai (chi doc)
     * va canh bao vuot ton (khong chan cung tai Luot 3 de Luot 4 kiem thu BR-05/BR-06).
     */
    @Transactional(readOnly = true)
    public List<CartLineView> buildCartLines(Cart cart) {
        List<CartLineView> lines = new ArrayList<>();
        if (cart == null || cart.isEmpty()) {
            return lines;
        }

        for (CartItem item : cart) {
            Product rawProduct = item.getProduct();
            int qty = item.getQuantity().getAmount().intValue();
            MonetaryAmount lineTotal = calculateLineTotal(item);

            String productId = rawProduct.getId() != null ? rawProduct.getId().toString() : "";
            String productCode = "";
            String productName = item.getProductName();
            String categoryName = "";
            String unitPriceFormatted = FurnitureProduct.formatVnd(rawProduct.getPrice());
            long stockQuantity = 0L;
            boolean discontinued = false;

            if (rawProduct instanceof FurnitureProduct fp) {
                FurnitureProduct latest = productService.findById(fp.getId()).orElse(fp);
                productCode = latest.getProductCode();
                productName = latest.getName();
                categoryName = latest.getFurnitureCategory() != null
                        ? latest.getFurnitureCategory().getDisplayName()
                        : "";
                stockQuantity = productService.getStockQuantity(latest);
                discontinued = latest.isDiscontinued();
            }

            lines.add(new CartLineView(
                    item.getId(),
                    productId,
                    productCode,
                    productName,
                    categoryName,
                    unitPriceFormatted,
                    qty,
                    FurnitureProduct.formatVnd(lineTotal),
                    stockQuantity,
                    qty > stockQuantity,
                    discontinued
            ));
        }

        lines.sort(Comparator.comparing(CartLineView::productCode, String.CASE_INSENSITIVE_ORDER));
        return lines;
    }

    private void requireCart(Cart cart) {
        if (cart == null) {
            throw new IllegalArgumentException("Giỏ hàng phiên làm việc không hợp lệ.");
        }
    }
}
