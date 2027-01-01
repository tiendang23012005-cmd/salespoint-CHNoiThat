package vn.edu.qnu.furniture.sales;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;

import javax.money.MonetaryAmount;

import org.salespointframework.order.Order;
import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.order.OrderLine;
import org.salespointframework.order.OrderManagement;
import org.salespointframework.order.OrderStatus;
import org.salespointframework.payment.Cash;
import org.salespointframework.payment.PaymentMethod;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.accounts.Roles;
import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductService;

/**
 * Dich vu tra cuu lich su don hang & loc theo khoang ngay (FR-12, EX-01, BR-08,
 * BR-09, BR-10).
 *
 * <p>
 * Dong goi du lieu sang DTO phang ben trong
 * {@code @Transactional(readOnly = true)}
 * de dam bao an toan tuyet doi khi {@code spring.jpa.open-in-view=false}.
 * </p>
 */
@Service
public class OrderQueryService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    /**
     * DTO tom tat 1 don hang cho man hinh danh sach (/orders, /orders/all).
     */
    public record OrderSummaryView(String orderId,
            String shortOrderId,
            LocalDateTime dateCreated,
            String dateCreatedFormatted,
            String sellerName,
            String sellerUsername,
            OrderStatus status,
            String statusLabel,
            String statusCssClass,
            int lineCount,
            int totalQuantity,
            long totalAmountVnd,
            String totalFormatted) {
    }

    /**
     * DTO dong hang sao chep ten & don gia tai thoi diem ban (BR-08).
     */
    public record OrderLineView(String productId,
            String productCode,
            String productName,
            long unitPriceVnd,
            String unitPriceFormatted,
            int quantity,
            long lineTotalVnd,
            String lineTotalFormatted) {
    }

    /**
     * DTO chi tiet 1 don hang kem danh sach OrderLine cho man hinh /orders/{id}.
     */
    public record OrderDetailView(String orderId,
            String shortOrderId,
            LocalDateTime dateCreated,
            String dateCreatedFormatted,
            String sellerName,
            String sellerUsername,
            OrderStatus status,
            String statusLabel,
            String statusCssClass,
            String paymentMethodLabel,
            int totalQuantity,
            long totalAmountVnd,
            String totalFormatted,
            List<OrderLineView> lines) {
    }

    private final OrderManagement<Order> orderManagement;
    private final AccountService accountService;
    private final ProductService productService;

    public OrderQueryService(OrderManagement<Order> orderManagement,
            AccountService accountService,
            ProductService productService) {
        this.orderManagement = orderManagement;
        this.accountService = accountService;
        this.productService = productService;
    }

    /**
     * Tra cuu danh sach don hang theo quyen (FR-12, BR-09) va loc khoang ngay
     * (EX-01).
     *
     * <p>
     * Quan ly (MANAGER) xem tat ca don; Nhan vien (EMPLOYEE) chi xem don do minh
     * lap.
     * Ket qua sap xep moi nhat truoc.
     * </p>
     */
    @Transactional(readOnly = true)
    public List<Order> findOrders(UserAccount viewer, LocalDate fromDate, LocalDate toDate) {
        if (viewer == null) {
            throw new IllegalArgumentException("Không xác định được tài khoản người dùng.");
        }

        // EX-01: Kiem tra tinh hop le cua khoang ngay loc
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Ngày bắt đầu không được lớn hơn ngày kết thúc.");
        }

        // BR-09, GD-12: Phan quyen pham vi du lieu theo vai tro phia may chu
        List<Order> rawOrders = isManager(viewer)
                ? orderManagement.findAll(Pageable.unpaged()).getContent()
                : orderManagement.findBy(viewer).toList();

        return rawOrders.stream()
                .filter(order -> matchesDateRange(order, fromDate, toDate))
                .sorted(Comparator.comparing(
                        Order::getDateCreated,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    /**
     * Tra cuu chi tiet 1 don hang kem kiem tra quyen so huu phia may chu (FR-12,
     * BR-09, GD-12).
     *
     * @throws NoSuchElementException neu khong tim thay don hang
     * @throws AccessDeniedException  neu EMPLOYEE co truy cap don hang cua nhan
     *                                vien khac (tra HTTP 403)
     */
    @Transactional(readOnly = true)
    public Order findOrderDetail(OrderIdentifier orderId, UserAccount viewer) {
        if (viewer == null) {
            throw new IllegalArgumentException("Không xác định được tài khoản người dùng.");
        }
        if (orderId == null) {
            throw new NoSuchElementException("Không tìm thấy đơn hàng.");
        }

        Order order = orderManagement.get(orderId)
                .orElseThrow(() -> new NoSuchElementException("Không tìm thấy đơn hàng."));

        // BR-09, GD-12: Chan tuyet doi EMPLOYEE xem truc tiep don hang cua nhan vien
        // khac
        if (!canViewOrder(order, viewer)) {
            throw new AccessDeniedException("Bạn không có quyền xem đơn hàng này.");
        }

        return order;
    }

    /**
     * Tra ve danh sach DTO tom tat don hang an toan voi open-in-view=false (FR-12,
     * EX-01).
     */
    @Transactional(readOnly = true)
    public List<OrderSummaryView> findOrderSummaries(UserAccount viewer,
            LocalDate fromDate,
            LocalDate toDate) {
        List<Order> orders = findOrders(viewer, fromDate, toDate);
        List<OrderSummaryView> views = new ArrayList<>(orders.size());
        for (Order order : orders) {
            views.add(toSummaryView(order));
        }
        return views;
    }

    /**
     * Tra ve DTO chi tiet don hang kem danh sach OrderLine (BR-08, BR-09, BR-10).
     */
    @Transactional(readOnly = true)
    public OrderDetailView findOrderDetailView(OrderIdentifier orderId, UserAccount viewer) {
        Order order = findOrderDetail(orderId, viewer);
        return toDetailView(order);
    }

    /**
     * Dem tong so don hang trong he thong (phuc vu thong ke nhanh Dashboard Quan
     * ly).
     */
    @Transactional(readOnly = true)
    public long countAllOrders() {
        return orderManagement.findAll(Pageable.unpaged()).getTotalElements();
    }

    /**
     * Dem so don hang theo quyen cua nguoi dung (phuc vu thong ke nhanh Dashboard
     * Nhan vien).
     */
    @Transactional(readOnly = true)
    public long countOrdersForViewer(UserAccount viewer) {
        if (viewer == null) {
            return 0L;
        }
        if (isManager(viewer)) {
            return countAllOrders();
        }
        return orderManagement.findBy(viewer).stream().count();
    }

    /**
     * Anh xa nhan trang thai tieng Viet cho OrderStatus cua Salespoint 10.1.0
     * (BR-10).
     * Luu y: Salespoint 10.1.0 dung ten hang CANCELED (1 chu L).
     */
    public static String getStatusLabel(OrderStatus status) {
        if (status == null) {
            return "Không xác định";
        }
        return switch (status) {
            case OPEN -> "Đang lập";
            case PAID -> "Đã thanh toán";
            case COMPLETED -> "Hoàn tất";
            case CANCELED -> "Đã hủy";
        };
    }

    public static String getStatusCssClass(OrderStatus status) {
        if (status == null) {
            return "status-discontinued";
        }
        return switch (status) {
            case OPEN -> "status-dev";
            case PAID -> "status-info";
            case COMPLETED -> "status-ready";
            case CANCELED -> "status-discontinued";
        };
    }

    private OrderSummaryView toSummaryView(Order order) {
        String idStr = order.getId() != null ? order.getId().toString() : "";
        LocalDateTime createdAt = order.getDateCreated();
        int lineCount = 0;
        int totalQty = 0;
        long totalVnd = 0L;

        for (OrderLine line : order.getOrderLines()) {
            lineCount++;
            totalQty += line.getQuantity().getAmount().intValue();
            totalVnd += FurnitureProduct.toVndAmount(line.getPrice());
        }

        return new OrderSummaryView(
                idStr,
                shortenId(idStr),
                createdAt,
                formatDateTime(createdAt),
                accountService.getDisplayNameById(order.getUserAccountIdentifier()),
                accountService.getUsernameById(order.getUserAccountIdentifier()),
                order.getOrderStatus(),
                getStatusLabel(order.getOrderStatus()),
                getStatusCssClass(order.getOrderStatus()),
                lineCount,
                totalQty,
                totalVnd,
                FurnitureProduct.formatVnd(totalVnd));
    }

    private OrderDetailView toDetailView(Order order) {
        String idStr = order.getId() != null ? order.getId().toString() : "";
        LocalDateTime createdAt = order.getDateCreated();
        int totalQty = 0;
        long totalVnd = 0L;
        List<OrderLineView> lineViews = new ArrayList<>();

        // BR-08: Lay ten san pham va don gia sao chep trong OrderLine tai thoi diem ban
        for (OrderLine line : order.getOrderLines()) {
            int qty = line.getQuantity().getAmount().intValue();
            MonetaryAmount linePrice = line.getPrice();
            long lineTotalVnd = FurnitureProduct.toVndAmount(linePrice);
            long unitPriceVnd = qty > 0 ? lineTotalVnd / qty : 0L;

            String productIdStr = line.getProductIdentifier() != null
                    ? line.getProductIdentifier().toString()
                    : "";
            String productCode = productService.findById(line.getProductIdentifier())
                    .map(FurnitureProduct::getProductCode)
                    .orElse("—");

            totalQty += qty;
            totalVnd += lineTotalVnd;

            lineViews.add(new OrderLineView(
                    productIdStr,
                    productCode,
                    line.getProductName(),
                    unitPriceVnd,
                    FurnitureProduct.formatVnd(unitPriceVnd),
                    qty,
                    lineTotalVnd,
                    FurnitureProduct.formatVnd(lineTotalVnd)));
        }

        return new OrderDetailView(
                idStr,
                shortenId(idStr),
                createdAt,
                formatDateTime(createdAt),
                accountService.getDisplayNameById(order.getUserAccountIdentifier()),
                accountService.getUsernameById(order.getUserAccountIdentifier()),
                order.getOrderStatus(),
                getStatusLabel(order.getOrderStatus()),
                getStatusCssClass(order.getOrderStatus()),
                formatPaymentMethod(order.getPaymentMethod()),
                totalQty,
                totalVnd,
                FurnitureProduct.formatVnd(totalVnd),
                lineViews);
    }

    private boolean isManager(UserAccount account) {
        return account.hasRole(Roles.MANAGER);
    }

    private boolean canViewOrder(Order order, UserAccount viewer) {
        if (isManager(viewer)) {
            return true;
        }
        return viewer.getId() != null
                && viewer.getId().equals(order.getUserAccountIdentifier());
    }

    private boolean matchesDateRange(Order order, LocalDate fromDate, LocalDate toDate) {
        if (fromDate == null && toDate == null) {
            return true;
        }
        LocalDateTime createdAt = order.getDateCreated();
        if (createdAt == null) {
            return false;
        }
        LocalDate orderDate = createdAt.toLocalDate();
        if (fromDate != null && orderDate.isBefore(fromDate)) {
            return false;
        }
        if (toDate != null && orderDate.isAfter(toDate)) {
            return false;
        }
        return true;
    }

    private String formatDateTime(LocalDateTime dateTime) {
        return dateTime == null ? "—" : dateTime.format(DATE_TIME_FORMATTER);
    }

    private String formatPaymentMethod(PaymentMethod paymentMethod) {
        if (paymentMethod == null || paymentMethod instanceof Cash) {
            return "Thanh toán mô phỏng tại quầy (Tiền mặt)";
        }
        return "Thanh toán mô phỏng tại quầy";
    }

    private String shortenId(String idStr) {
        if (idStr == null || idStr.length() <= 12) {
            return idStr == null ? "" : idStr;
        }
        return idStr.substring(0, 8).toUpperCase();
    }
}
