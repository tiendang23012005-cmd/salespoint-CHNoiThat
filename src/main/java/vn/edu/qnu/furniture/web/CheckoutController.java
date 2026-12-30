
package vn.edu.qnu.furniture.web;

import java.util.List;
import java.util.Optional;

import javax.money.MonetaryAmount;

import jakarta.servlet.http.HttpSession;

import org.salespointframework.order.Cart;
import org.salespointframework.order.Order;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.sales.CartService;
import vn.edu.qnu.furniture.sales.CartService.CartLineView;
import vn.edu.qnu.furniture.sales.SalesService;

/**
 * Dieu phoi trang xac nhan thanh toan va ket qua ban hang.
 */
@Controller
@RequestMapping("/checkout")
@PreAuthorize("hasRole('EMPLOYEE')")
public class CheckoutController {

    private final CartService cartService;
    private final AccountService accountService;
    private final SalesService salesService;

    public CheckoutController(
            CartService cartService,
            AccountService accountService,
            SalesService salesService) {

        this.cartService = cartService;
        this.accountService = accountService;
        this.salesService = salesService;
    }

    /**
     * Hien thi thong tin gio hang truoc khi xac nhan thanh toan.
     */
    @GetMapping
    public String confirmPage(HttpSession session, Model model) {

        Cart cart = getOrCreateCart(session);

        if (cart.isEmpty()) {
            model.addAttribute(
                    "errorMessage",
                    "Giỏ hàng đang trống. Vui lòng chọn sản phẩm trước khi thanh toán.");

            return "redirect:/cart";
        }

        populateCartModel(cart, model);

        return "checkout/confirm";
    }

    /**
     * Xac nhan ban hang va thanh toan mo phong.
     */
    @PostMapping("/confirm")
    public String confirmCheckout(
            HttpSession session,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        Cart cart = getOrCreateCart(session);

        if (cart.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Giỏ hàng đang trống, không thể xác nhận bán hàng.");

            return "redirect:/cart";
        }

        if (authentication == null || authentication.getName() == null) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Không xác định được tài khoản nhân viên đang đăng nhập.");

            return "redirect:/cart";
        }

        Optional<UserAccount> sellerOpt =
                accountService.findByUsername(authentication.getName());

        if (sellerOpt.isEmpty()) {
            populateCartModel(cart, model);
            model.addAttribute(
                    "errorMessage",
                    "Không tìm thấy tài khoản nhân viên đang đăng nhập.");

            return "checkout/confirm";
        }

        try {
            Order order = salesService.checkout(cart, sellerOpt.get());

            model.addAttribute("order", order);
            model.addAttribute(
                    "totalFormatted",
                    FurnitureProduct.formatVnd(order.getTotal()));

            model.addAttribute(
                    "orderId",
                    order.getId().toString());

            return "checkout/result";

        } catch (IllegalArgumentException | IllegalStateException ex) {

            populateCartModel(cart, model);
            model.addAttribute("errorMessage", ex.getMessage());

            return "checkout/confirm";
        }
    }

    private void populateCartModel(Cart cart, Model model) {

        List<CartLineView> cartLines =
                cartService.buildCartLines(cart);

        MonetaryAmount total =
                cartService.calculateTotal(cart);

        model.addAttribute("cartLines", cartLines);
        model.addAttribute("totalQuantity",
                cartService.countTotalQuantity(cart));
        model.addAttribute("totalFormatted",
                FurnitureProduct.formatVnd(total));
        model.addAttribute("hasStockWarning",
                cartLines.stream().anyMatch(CartLineView::exceedsStock));
    }

    private Cart getOrCreateCart(HttpSession session) {

        Object existing =
                session.getAttribute(CartService.CART_SESSION_KEY);

        if (existing instanceof Cart cart) {
            return cart;
        }

        Cart cart = new Cart();

        session.setAttribute(
                CartService.CART_SESSION_KEY,
                cart);

        return cart;
    }
}
