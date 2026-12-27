
package vn.edu.qnu.furniture.inventory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.inventory.UniqueInventory;
import org.salespointframework.inventory.UniqueInventoryItem;
import org.salespointframework.quantity.Quantity;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductService;

@Service
public class StockService {

    private final ProductService productService;
    private final AccountService accountService;
    private final UniqueInventory<UniqueInventoryItem> inventory;
    private final StockReceiptRepository stockReceiptRepository;

    public StockService(
            ProductService productService,
            AccountService accountService,
            UniqueInventory<UniqueInventoryItem> inventory,
            StockReceiptRepository stockReceiptRepository) {

        this.productService = productService;
        this.accountService = accountService;
        this.inventory = inventory;
        this.stockReceiptRepository = stockReceiptRepository;
    }

    /**
     * Lấy danh sách sản phẩm được phép hiển thị trong trang tồn kho.
     */
    @Transactional(readOnly = true)
    public List<FurnitureProduct> findProductsForInventory(boolean isManager) {
        return productService.findAllForRole(isManager);
    }

    /**
     * Lấy số lượng tồn kho của một sản phẩm.
     */
    @Transactional(readOnly = true)
    public long getStockQuantity(FurnitureProduct product) {
        return productService.getStockQuantity(product);
    }

    /**
     * Lấy số lượng tồn kho của nhiều sản phẩm.
     */
    @Transactional(readOnly = true)
    public Map<String, Long> getStockMap(List<FurnitureProduct> products) {
        return productService.getStockMap(products);
    }

    /**
     * Lấy toàn bộ lịch sử nhập kho, mới nhất trước.
     */
    @Transactional(readOnly = true)
    public List<StockReceipt> findAllReceipts() {
        return stockReceiptRepository.findAllWithDetails();
    }

    /**
     * Lấy lịch sử nhập kho theo sản phẩm.
     */
    @Transactional(readOnly = true)
    public List<StockReceipt> findReceiptsByProduct(FurnitureProduct product) {
        return stockReceiptRepository
                .findByProductOrderByReceivedAtDesc(product);
    }

    /**
     * Nhập thêm hàng vào kho.
     *
     * BR-13: Số lượng nhập phải là số nguyên dương.
     * BR-14: Sản phẩm phải tồn tại.
     * BR-15: Người thực hiện phải tồn tại.
     * BR-16: Phải cập nhật tồn kho và lưu lịch sử nhập hàng.
     */
    @Transactional
    public StockReceipt importStock(
            ProductIdentifier productId,
            int quantity,
            String username) {

        // BR-13: Không chấp nhận số lượng nhỏ hơn hoặc bằng 0.
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Số lượng nhập phải lớn hơn 0.");
        }

        if (productId == null) {
            throw new IllegalArgumentException(
                    "Vui lòng chọn sản phẩm cần nhập kho.");
        }

        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException(
                    "Không xác định được người thực hiện nhập kho.");
        }

        // BR-14: Kiểm tra sản phẩm có tồn tại hay không.
        FurnitureProduct product = productService.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Sản phẩm không tồn tại."));

        // BR-15: Xác định tài khoản người nhập kho.
        UserAccount receivedBy = accountService.findByUsername(username)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Không tìm thấy tài khoản người nhập kho."));

        // Lấy bản ghi tồn kho của sản phẩm.
        // Nếu chưa có thì khởi tạo với số lượng bằng 0.
        UniqueInventoryItem inventoryItem = inventory
                .findByProduct(product)
                .orElseGet(() -> new UniqueInventoryItem(
                        product,
                        Quantity.of(0)));

        // BR-16: Cộng số lượng nhập vào tồn kho Salespoint.
        inventoryItem.increaseQuantity(Quantity.of(quantity));
        inventory.save(inventoryItem);

        // Lưu lịch sử nhập kho.
        StockReceipt receipt = new StockReceipt(
                product,
                quantity,
                LocalDateTime.now(),
                receivedBy);

        return stockReceiptRepository.save(receipt);
    }
}
