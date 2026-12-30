
package vn.edu.qnu.furniture.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Giu cac route placeholder cho chuc nang chua trien khai
 * va trang tu choi truy cap 403.
 *
 * Checkout chinh thuc duoc xu ly boi CheckoutController.
 * Inventory chinh thuc duoc xu ly boi StockController.
 */
@Controller
public class FeaturePlaceholderController {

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
    public String accessDenied(
            HttpServletRequest request,
            HttpServletResponse response,
            Model model) {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);

        Object originalUri = request.getAttribute(
                "jakarta.servlet.forward.request_uri");

        model.addAttribute(
                "requestedUri",
                originalUri != null
                        ? originalUri.toString()
                        : request.getRequestURI());

        return "error/403";
    }

    private String comingSoon(
            Model model,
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
