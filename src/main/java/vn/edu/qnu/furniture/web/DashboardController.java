package vn.edu.qnu.furniture.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.accounts.Roles;

/**
 * Controller dieu phoi Dashboard rieng cho MANAGER va EMPLOYEE.
 */
@Controller
public class DashboardController {

    private final AccountService accountService;

    public DashboardController(AccountService accountService) {
        this.accountService = accountService;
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
        return "dashboard/manager";
    }

    @GetMapping("/employee/dashboard")
    @PreAuthorize("hasRole('EMPLOYEE')")
    public String employeeDashboard() {
        return "dashboard/employee";
    }
}
