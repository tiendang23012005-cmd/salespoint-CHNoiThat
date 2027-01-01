package vn.edu.qnu.furniture.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.accounts.Roles;
import vn.edu.qnu.furniture.catalog.ProductService;
import vn.edu.qnu.furniture.sales.OrderQueryService;

/**
 * Controller dieu phoi Dashboard rieng cho MANAGER va EMPLOYEE voi so lieu thong ke tong quan.
 */
@Controller
public class DashboardController {

    private final AccountService accountService;
    private final ProductService productService;
    private final OrderQueryService orderQueryService;

    public DashboardController(AccountService accountService,
                               ProductService productService,
                               OrderQueryService orderQueryService) {
        this.accountService = accountService;
        this.productService = productService;
        this.orderQueryService = orderQueryService;
    }

    @GetMapping("/dashboard")
    public String dispatchDashboard(Authentication authentication) {
        boolean isManager = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + Roles.MANAGER_NAME));
        if (isManager) {
            return "redirect:/manager/dashboard";
        }
        return "redirect:/employee/dashboard";
    }

    @GetMapping("/manager/dashboard")
    @PreAuthorize("hasRole('MANAGER')")
    public String managerDashboard(Model model) {
        model.addAttribute("totalAccounts", accountService.countAllAccounts());
        model.addAttribute("totalProducts", productService.findAllForRole(true).size());
        model.addAttribute("totalOrders", orderQueryService.countAllOrders());
        return "dashboard/manager";
    }

    @GetMapping("/employee/dashboard")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public String employeeDashboard(Authentication authentication, Model model) {
        model.addAttribute("activeProducts", productService.findAllForRole(false).size());
        long myOrdersCount = accountService.findByUsername(authentication.getName())
                .map(orderQueryService::countOrdersForViewer)
                .orElse(0L);
        model.addAttribute("myOrdersCount", myOrdersCount);
        return "dashboard/employee";
    }
}
