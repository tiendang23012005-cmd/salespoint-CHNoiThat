package vn.edu.qnu.furniture.web;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.accounts.AccountService.AccountSummary;

/**
 * Controller dang nhap va ho so tai khoan (package web, ten lop LoginController theo class-glossary.md muc 5).
 */
@Controller
public class LoginController {

    private final AccountService accountService;

    public LoginController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/login")
    public String loginPage(Authentication authentication) {
        if (isAuthenticated(authentication)) {
            return "redirect:/dashboard";
        }
        return "auth/login";
    }

    @GetMapping("/account/profile")
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String profilePage(Authentication authentication, Model model) {
        AccountSummary account = accountService.getSummaryByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản hiện hành."));
        model.addAttribute("account", account);
        return "account/profile";
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
