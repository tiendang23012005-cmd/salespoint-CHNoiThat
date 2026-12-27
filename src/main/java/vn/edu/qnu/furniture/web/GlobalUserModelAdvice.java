package vn.edu.qnu.furniture.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import org.salespointframework.order.Cart;
import org.salespointframework.order.CartItem;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.accounts.Roles;
import vn.edu.qnu.furniture.sales.CartService;

/**
 * Cung cap thong tin nguoi dung cho layout chung.
 * Doc quyen truc tiep tu Authentication.getAuthorities() de tranh LazyInitializationException khi open-in-view=false.
 */
@ControllerAdvice(annotations = Controller.class)
public class GlobalUserModelAdvice {

    private final AccountService accountService;

    public GlobalUserModelAdvice(AccountService accountService) {
        this.accountService = accountService;
    }

    @ModelAttribute("currentDisplayName")
    public String currentDisplayName() {
        Authentication auth = getAuthenticated();
        return auth == null ? "" : accountService.getDisplayNameByUsername(auth.getName());
    }

    @ModelAttribute("currentUsername")
    public String currentUsername() {
        Authentication auth = getAuthenticated();
        return auth == null ? "" : auth.getName();
    }

    @ModelAttribute("currentRoleLabel")
    public String currentRoleLabel() {
        Authentication auth = getAuthenticated();
        if (auth == null) {
            return "";
        }
        if (hasAuthority(auth, "ROLE_" + Roles.MANAGER_NAME)) {
            return "Quản lý cửa hàng";
        }
        if (hasAuthority(auth, "ROLE_" + Roles.EMPLOYEE_NAME)) {
            return "Nhân viên bán hàng";
        }
        return "Người dùng";
    }

    @ModelAttribute("isManager")
    public boolean isManager() {
        Authentication auth = getAuthenticated();
        return auth != null && hasAuthority(auth, "ROLE_" + Roles.MANAGER_NAME);
    }

    @ModelAttribute("isEmployee")
    public boolean isEmployee() {
        Authentication auth = getAuthenticated();
        return auth != null && hasAuthority(auth, "ROLE_" + Roles.EMPLOYEE_NAME);
    }

    /**
     * Cung cap tong so luong mon hang trong gio cua EMPLOYEE cho thanh menu.
     * Chi doc session hien co (getSession(false)), khong tu tao session moi khi chua dang nhap.
     */
    @ModelAttribute("cartItemCount")
    public int cartItemCount(HttpServletRequest request) {
        Authentication auth = getAuthenticated();
        if (auth == null || !hasAuthority(auth, "ROLE_" + Roles.EMPLOYEE_NAME)) {
            return 0;
        }
        HttpSession session = request.getSession(false);
        if (session == null) {
            return 0;
        }
        Object attr = session.getAttribute(CartService.CART_SESSION_KEY);
        if (!(attr instanceof Cart cart) || cart.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (CartItem item : cart) {
            total += item.getQuantity().getAmount().intValue();
        }
        return total;
    }

    private Authentication getAuthenticated() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return auth;
    }

    private boolean hasAuthority(Authentication auth, String authority) {
        return auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals(authority));
    }
}
