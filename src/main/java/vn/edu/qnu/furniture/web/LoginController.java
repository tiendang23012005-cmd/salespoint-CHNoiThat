package vn.edu.qnu.furniture.web;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.accounts.AccountService.AccountSummary;
import vn.edu.qnu.furniture.accounts.RegistrationForm;

/**
 * Controller dang nhap, dang ky va ho so tai khoan (package web, ten lop LoginController theo class-glossary.md muc 5).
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

    @GetMapping("/register")
    public String registerPage(Authentication authentication, Model model) {
        if (isAuthenticated(authentication)) {
            return "redirect:/dashboard";
        }
        if (!model.containsAttribute("registrationForm")) {
            model.addAttribute("registrationForm", new RegistrationForm());
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String handleRegister(@Valid @ModelAttribute("registrationForm") RegistrationForm form,
                                 BindingResult bindingResult,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (form.getPassword() != null && form.getConfirmPassword() != null
                && !form.getPassword().equals(form.getConfirmPassword())) {
            bindingResult.rejectValue("confirmPassword", "password.mismatch", "Mật khẩu xác nhận không khớp.");
        }

        if (bindingResult.hasErrors()) {
            return "auth/register";
        }

        try {
            accountService.registerEmployee(form);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "auth/register";
        }

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Đăng ký thành công! Tài khoản của bạn đã được cấp quyền Nhân viên bán hàng (EMPLOYEE)."
        );
        return "redirect:/login";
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
