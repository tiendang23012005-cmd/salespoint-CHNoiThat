
package vn.edu.qnu.furniture.inventory;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import vn.edu.qnu.furniture.catalog.FurnitureProduct;

@Repository
public interface StockReceiptRepository
        extends CrudRepository<StockReceipt, Long> {

    /**
     * Lấy lịch sử nhập kho cùng thông tin sản phẩm và người nhập.
     * JOIN FETCH tránh lỗi LazyInitializationException khi hiển thị.
     */
    @Query("""
            SELECT receipt
            FROM StockReceipt receipt
            JOIN FETCH receipt.product
            JOIN FETCH receipt.receivedBy
            ORDER BY receipt.receivedAt DESC
            """)
    List<StockReceipt> findAllWithDetails();

    /**
     * Lấy lịch sử nhập kho theo sản phẩm.
     */
    List<StockReceipt> findByProductOrderByReceivedAtDesc(
            FurnitureProduct product);
}
