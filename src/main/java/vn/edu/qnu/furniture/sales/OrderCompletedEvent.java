
package vn.edu.qnu.furniture.sales;

import org.salespointframework.order.Order;

/**
 * Su kien duoc phat khi mot don hang da hoan tat.
 */
public record OrderCompletedEvent(Order order) {

    public OrderCompletedEvent {
        if (order == null) {
            throw new IllegalArgumentException(
                    "Đơn hàng trong sự kiện không được để trống.");
        }
    }
}
