
package vn.edu.qnu.furniture.sales;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Observer lang nghe su kien don hang hoan tat.
 */
@Component
public class OrderCompletedListener {

    private static final Logger log =
            LoggerFactory.getLogger(OrderCompletedListener.class);

    @EventListener
    public void handleOrderCompleted(OrderCompletedEvent event) {

        log.info(
                "Đơn hàng {} đã hoàn tất. Tổng tiền: {}",
                event.order().getId(),
                event.order().getTotal());
    }
}
