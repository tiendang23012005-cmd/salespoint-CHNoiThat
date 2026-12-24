package vn.edu.qnu.furniture.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Giu cho cac route Luot 1..5 (hien thi "Dang phat trien") va trang tu choi truy cap 403.
 * Khi trien khai that, tach tung route sang ProductController, StockController, CartController, OrderController.
 */
@Controller
public class FeaturePlaceholderController {

    @GetMapping("/products")
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String viewProducts(Model model) {
        return comingSoon(model, "products",
                "Xem và tìm kiếm sản phẩm",
                "Lượt 1 – Trần Văn Mạnh",
                "FR-03, UC-06",
                "Danh sách, tìm kiếm theo tên/mã và xem chi tiết sản phẩm nội thất.");
    }

    @GetMapping("/products/manage")
    @PreAuthorize("hasRole('MANAGER')")
    public String manageProducts(Model model) {
        return comingSoon(model, "products-manage",
                "Quản lý thông tin sản phẩm",
                "Lượt 1 – Trần Văn Mạnh",
                "FR-04, UC-02",
                "Thêm mới, cập nhật và ngừng kinh doanh sản phẩm (xóa mềm bằng BusinessStatus.DISCONTINUED).");
    }

    @GetMapping("/inventory")
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String viewInventory(Model model) {
        return comingSoon(model, "inventory",
                "Xem tồn kho",
                "Lượt 2 – Nguyễn Tấn Phao",
                "FR-05, UC-07",
                "Theo dõi số lượng tồn kho hiện tại qua UniqueInventoryItem của Salespoint.");
    }

    @GetMapping("/inventory/import")
    @PreAuthorize("hasRole('MANAGER')")
    public String importInventory(Model model) {
        return comingSoon(model, "inventory-import",
                "Nhập thêm hàng & Lịch sử nhập kho",
                "Lượt 2 – Nguyễn Tấn Phao",
                "FR-06, UC-03",
                "Ghi nhận phiếu nhập hàng (StockReceipt) và cộng tồn kho trên Salespoint Inventory.");
    }

    @GetMapping("/cart")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public String cartPage(Model model) {
        return comingSoon(model, "cart",
                "Giỏ hàng & Tính tiền",
                "Lượt 3 – Trần Văn Mạnh",
                "FR-07, FR-08, UC-08",
                "Thêm, cập nhật số lượng, xóa dòng sản phẩm và tính tổng tiền phía máy chủ.");
    }

    @GetMapping("/checkout")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public String checkoutPage(Model model) {
        return comingSoon(model, "checkout",
                "Xác nhận bán hàng (Thanh toán mô phỏng)",
                "Lượt 4 – Nguyễn Tấn Phao",
                "FR-09, FR-10, FR-11, UC-04",
                "Gọi SalesService.checkout(Cart, UserAccount), kiểm tra tồn kho và lưu đơn hàng.");
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String ordersPage(Model model) {
        return comingSoon(model, "orders",
                "Tra cứu lịch sử đơn hàng",
                "Lượt 5 – Trần Văn Mạnh",
                "FR-12, EX-01, UC-05, UC-10",
                "Quản lý xem tất cả đơn hàng; nhân viên chỉ xem các đơn do chính mình lập.");
    }

    @GetMapping("/orders/all")
    @PreAuthorize("hasRole('MANAGER')")
    public String allOrdersPage(Model model) {
        return comingSoon(model, "orders-all",
                "Quản lý tất cả đơn hàng",
                "Lượt 5 – Trần Văn Mạnh",
                "FR-12, UC-05",
                "Chế độ xem toàn bộ lịch sử đơn hàng dành riêng cho Quản lý cửa hàng.");
    }

    @RequestMapping("/access-denied")
    public String accessDenied(HttpServletRequest request, HttpServletResponse response, Model model) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        Object originalUri = request.getAttribute("jakarta.servlet.forward.request_uri");
        model.addAttribute("requestedUri", originalUri != null ? originalUri.toString() : request.getRequestURI());
        return "error/403";
    }

    private String comingSoon(Model model,
                              String activeMenu,
                              String featureName,
                              String ownerPhase,
                              String requirementCode,
                              String description) {
        model.addAttribute("activeMenu", activeMenu);
        model.addAttribute("featureName", featureName);
        model.addAttribute("ownerPhase", ownerPhase);
        model.addAttribute("requirementCode", requirementCode);
        model.addAttribute("featureDescription", description);
        return "common/coming-soon";
    }
}
