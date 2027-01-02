package vn.edu.qnu.furniture.web;

import jakarta.validation.Valid;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.edu.qnu.furniture.accounts.AccountForm;
import vn.edu.qnu.furniture.accounts.AccountService;

/**
 * Quan ly tai khoan, chi danh cho MANAGER (FR-13, BR-09). Nghiep vu nam o AccountService.
 */
@Controller
@RequestMapping("/manager/accounts")
@PreAuthorize("hasRole('MANAGER')")
public class AccountController {

    private static final String LIST = "redirect:/manager/accounts";

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public String list(Model model) {
        model.addAttribute("accounts", accountService.listAccounts());
        return "accounts/list";
    }

    @GetMapping("/new")
    public String createPage(Model model) {
        model.addAttribute("accountForm", new AccountForm());
        return "accounts/form";
    }

    @PostMapping("/new")
    public String create(@Valid @ModelAttribute("accountForm") AccountForm form,
                         BindingResult bindingResult,
                         Model model,
                         RedirectAttributes redirect) {
        if (bindingResult.hasErrors()) {
            return "accounts/form";
        }
        try {
            accountService.createAccount(form);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "accounts/form";
        }
        redirect.addFlashAttribute("successMessage", "Đã thêm tài khoản.");
        return LIST;
    }

    @GetMapping("/{id}/edit")
    public String editPage(@PathVariable String id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("accountForm", accountService.getForm(id));
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
            return LIST;
        }
        model.addAttribute("accountId", id);
        return "accounts/form";
    }

    @PostMapping("/{id}/edit")
    public String update(@PathVariable String id,
                         @Valid @ModelAttribute("accountForm") AccountForm form,
                         BindingResult bindingResult,
                         Authentication authentication,
                         Model model,
                         RedirectAttributes redirect) {
        model.addAttribute("accountId", id);
        if (bindingResult.hasErrors()) {
            return "accounts/form";
        }
        try {
            accountService.updateAccount(id, form, authentication.getName());
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            return "accounts/form";
        }
        redirect.addFlashAttribute("successMessage", "Đã cập nhật tài khoản.");
        return LIST;
    }

    @PostMapping("/{id}/delete")
    public String delete(@PathVariable String id, Authentication authentication, RedirectAttributes redirect) {
        try {
            accountService.deactivate(id, authentication.getName());
            redirect.addFlashAttribute("successMessage", "Đã xóa (vô hiệu hóa) tài khoản.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return LIST;
    }

    @PostMapping("/{id}/restore")
    public String restore(@PathVariable String id, RedirectAttributes redirect) {
        try {
            accountService.restore(id);
            redirect.addFlashAttribute("successMessage", "Đã khôi phục tài khoản.");
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return LIST;
    }
}
