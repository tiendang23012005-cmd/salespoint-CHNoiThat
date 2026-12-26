
package vn.edu.qnu.furniture.inventory;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import org.salespointframework.useraccount.UserAccount;

import vn.edu.qnu.furniture.catalog.FurnitureProduct;

/**
 * Phieu ghi nhan mot lan nhap kho cua mot san pham (FR-06, BR-13).
 */
@Entity
@Table(name = "stock_receipts")
public class StockReceipt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private FurnitureProduct product;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "received_at", nullable = false)
    private LocalDateTime receivedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "received_by", nullable = false)
    private UserAccount receivedBy;

    protected StockReceipt() {
        // Constructor danh cho JPA.
    }

    public StockReceipt(FurnitureProduct product,
                        int quantity,
                        LocalDateTime receivedAt,
                        UserAccount receivedBy) {
        if (product == null) {
            throw new IllegalArgumentException("Sản phẩm không được để trống.");
        }

        // BR-13: So luong nhap kho phai lon hon 0.
        if (quantity <= 0) {
            throw new IllegalArgumentException("Số lượng nhập phải lớn hơn 0.");
        }

        if (receivedAt == null) {
            throw new IllegalArgumentException("Thời gian nhập không được để trống.");
        }

        if (receivedBy == null) {
            throw new IllegalArgumentException("Người nhập không được để trống.");
        }

        this.product = product;
        this.quantity = quantity;
        this.receivedAt = receivedAt;
        this.receivedBy = receivedBy;
    }

    public Long getId() {
        return id;
    }

    public FurnitureProduct getProduct() {
        return product;
    }

    public int getQuantity() {
        return quantity;
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public UserAccount getReceivedBy() {
        return receivedBy;
    }
}
