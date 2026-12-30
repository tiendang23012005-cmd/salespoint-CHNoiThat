package vn.edu.qnu.furniture.sales;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.money.MonetaryAmount;

import org.salespointframework.catalog.Product;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.salespointframework.order.Order;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.payment.Cash;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductService;

/**
 * Dich vu xu ly nghiep vu ban hang (Facade).
 *
 * Kiem tra toan bo gio hang, tao don hang, thanh toan mo phong,
 * tru ton kho va phat su kien sau khi hoan tat.
 */
@Service
public class SalesService {

    private final OrderManagement<Order> orderManagement;
    private final UniqueInventory<UniqueInventoryItem> inventory;
    private final ProductService productService;
    private final ApplicationEventPublisher eventPublisher;

    public SalesService(
            OrderManagement<Order> orderManagement,
            UniqueInventory<UniqueInventoryItem> inventory,
            ProductService productService,
            ApplicationEventPublisher eventPublisher) {

        this.orderManagement = orderManagement;
        this.inventory = inventory;
        this.productService = productService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Xac nhan ban hang tu gio hang hien tai.
     *
     * @param cart gio hang Salespoint
     * @param seller tai khoan nhan vien lap don
     * @return don hang da hoan tat
     */
    @Transactional
    public Order checkout(Cart cart, UserAccount seller) {

        // Kiem tra gio hang va nhan vien.
        if (cart == null) {
            throw new IllegalArgumentException(
                    "Giỏ hàng không hợp lệ.");
        }

        if (cart.isEmpty()) {
            throw new IllegalArgumentException(
                    "Giỏ hàng đang trống, không thể xác nhận bán hàng.");
        }

        if (seller == null) {
            throw new IllegalArgumentException(
                    "Không xác định được nhân viên thực hiện bán hàng.");
        }

        /*
         * Buoc 1: Kiem tra toan bo dong hang truoc khi thay doi du lieu.
         */
        List<ValidatedLine> validatedLines = new ArrayList<>();

        for (CartItem cartItem : cart) {

            Product rawProduct = cartItem.getProduct();

            if (!(rawProduct instanceof FurnitureProduct cartProduct)) {
                throw new IllegalArgumentException(
                        "Giỏ hàng chứa sản phẩm không hợp lệ.");
            }

            FurnitureProduct product = productService.findById(cartProduct.getId())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Không tìm thấy sản phẩm '"
                                    + cartItem.getProductName()
                                    + "' trong hệ thống."));

            // BR-02: Chi ban san pham dang kinh doanh.
            if (!product.isActive()) {
                throw new IllegalStateException(
                        "Sản phẩm '" + product.getName()
                                + "' đã ngừng kinh doanh, không thể bán.");
            }

            // BR-03: Kiem tra gia ban VND hop le.
            MonetaryAmount price = product.getPrice();

            if (price == null
                    || !price.getCurrency().equals(FurnitureProduct.VND)
                    || !price.isPositive()
                    || price.getNumber().longValue() <= 0
                    || price.getNumber().doubleValue()
                    != price.getNumber().longValue()) {

                throw new IllegalStateException(
                        "Giá bán sản phẩm '" + product.getName()
                                + "' không hợp lệ. Giá phải là số nguyên dương VNĐ.");
            }

            // BR-01: So luong phai la so nguyen duong.
            BigDecimal quantityAmount =
                    cartItem.getQuantity().getAmount();

            if (quantityAmount == null
                    || quantityAmount.compareTo(BigDecimal.ZERO) <= 0
                    || quantityAmount.stripTrailingZeros().scale() > 0
                    || quantityAmount.compareTo(
                    BigDecimal.valueOf(Integer.MAX_VALUE)) > 0) {

                throw new IllegalArgumentException(
                        "Số lượng sản phẩm '" + product.getName()
                                + "' phải là số nguyên dương.");
            }

            int quantity = quantityAmount.intValueExact();

            // BR-05: Kiem tra ton kho.
            UniqueInventoryItem inventoryItem = inventory.findByProduct(product)
                    .orElseThrow(() -> new IllegalStateException(
                            "Sản phẩm '" + product.getName()
                                    + "' hiện không có dữ liệu tồn kho."));

            long available = inventoryItem.getQuantity()
                    .getAmount().longValue();

            if (available < quantity) {
                throw new IllegalStateException(
                        "Sản phẩm '" + product.getName()
                                + "' không đủ tồn kho. Số lượng yêu cầu: "
                                + quantity + ", tồn kho còn: " + available + ".");
            }

            validatedLines.add(new ValidatedLine(
                    product,
                    inventoryItem,
                    quantity));
        }

        /*
         * Buoc 2: Tao Order va OrderLine.
         * Gan Cash.CASH lam phuong thuc thanh toan mo phong.
         */
        Order order = new Order(seller.getId(), Cash.CASH);

        for (ValidatedLine line : validatedLines) {
            order.addOrderLine(
                    line.product(),
                    Quantity.of(line.quantity()));
        }

        /*
         * Quan trong:
         * Salespoint mac dinh tra ve 0 EUR khi danh sach ChargeLine rong.
         * Trong khi san pham cua he thong su dung VND.
         *
         * Them mot ChargeLine co gia tri 0 VND de tong tien ChargeLine
         * cung su dung VND, tranh loi Currency mismatch: VND/EUR.
         *
         * Dong nay khong lam tang tong tien don hang.
         */
        order.addChargeLine(
                FurnitureProduct.vnd(0),
                "Điều chỉnh tiền tệ VND (0đ)");

        orderManagement.save(order);

        /*
         * Buoc 3: Thanh toan mo phong.
         * Salespoint chuyen trang thai OPEN -> PAID.
         */
        boolean paid = orderManagement.payOrder(order);

        if (!paid) {
            throw new IllegalStateException(
                    "Không thể xác nhận thanh toán cho đơn hàng.");
        }
        

        /*
         * Buoc 5: Hoan tat don hang PAID -> COMPLETED.
         */
        try {
            orderManagement.completeOrder(order);
        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Không thể hoàn tất đơn hàng. Giao dịch đã bị hủy.",
                    ex);
        }

        /*
         * Buoc 6: Chi xoa gio hang sau khi cac thao tac thanh cong.
         */
        cart.clear();

        /*
         * Buoc 7: Phat su kien Observer sau khi don hang hoan tat.
         */
        eventPublisher.publishEvent(
                new OrderCompletedEvent(order));

        return order;
    }

    private record ValidatedLine(
            FurnitureProduct product,
            UniqueInventoryItem inventoryItem,
            int quantity) {
    }
}
