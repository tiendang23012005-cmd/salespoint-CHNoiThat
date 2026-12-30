
package vn.edu.qnu.furniture.web;

import java.util.List;
import java.util.Optional;

import javax.money.MonetaryAmount;

import jakarta.servlet.http.HttpSession;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.salespointframework.order.Cart;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.sales.CartService;
import vn.edu.qnu.furniture.sales.CartService.CartLineView;

/**
 * Controller dieu phoi chuc nang gio hang cho nhan vien ban hang.
 */
@Controller
@RequestMapping("/cart")
@PreAuthorize("hasRole('EMPLOYEE')")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public String viewCart(HttpSession session, Model model) {

        Cart cart = getOrCreateCart(session);

        List<CartLineView> cartLines =
                cartService.buildCartLines(cart);

        MonetaryAmount totalAmount =
                cartService.calculateTotal(cart);

        boolean hasStockWarning =
                cartLines.stream().anyMatch(CartLineView::exceedsStock);

        model.addAttribute("cartLines", cartLines);
        model.addAttribute("cartEmpty", cart.isEmpty());
        model.addAttribute(
                "totalQuantity",
                cartService.countTotalQuantity(cart));
        model.addAttribute(
                "totalAmountVnd",
                FurnitureProduct.toVndAmount(totalAmount));
        model.addAttribute(
                "totalFormatted",
                FurnitureProduct.formatVnd(totalAmount));
        model.addAttribute("hasStockWarning", hasStockWarning);

        return "cart/view";
    }

    @PostMapping("/add")
    public String addToCart(
            @RequestParam(name = "productId", required = false)
            String rawProductId,
            @RequestParam(name = "quantity", required = false)
            String rawQuantity,
            @RequestParam(name = "redirectTo", required = false)
            String redirectTo,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        String targetUrl = resolveSafeRedirect(redirectTo);

        Optional<ProductIdentifier> productIdOpt =
                parseProductIdentifier(rawProductId);

        if (productIdOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Sản phẩm không hợp lệ.");

            return "redirect:" + targetUrl;
        }

        Optional<Integer> quantityOpt =
                parsePositiveInteger(
                        rawQuantity,
                        redirectAttributes,
                        "Số lượng thêm vào giỏ phải là số nguyên dương lớn hơn 0.");

        if (quantityOpt.isEmpty()) {
            return "redirect:" + targetUrl;
        }

        Cart cart = getOrCreateCart(session);

        try {
            FurnitureProduct added =
                    cartService.addItemByProductId(
                            cart,
                            productIdOpt.get(),
                            quantityOpt.get());

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã thêm " + quantityOpt.get()
                            + " sản phẩm '" + added.getName()
                            + "' (" + added.getProductCode()
                            + ") vào giỏ hàng.");

            redirectAttributes.addFlashAttribute(
                    "addedToCart",
                    true);

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());
        }

        return "redirect:" + targetUrl;
    }

    @PostMapping("/update")
    public String updateQuantity(
            @RequestParam(name = "itemId", required = false)
            String itemId,
            @RequestParam(name = "quantity", required = false)
            String rawQuantity,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Optional<Integer> quantityOpt =
                parsePositiveInteger(
                        rawQuantity,
                        redirectAttributes,
                        "Số lượng cập nhật phải là số nguyên dương lớn hơn 0.");

        if (quantityOpt.isEmpty()) {
            return "redirect:/cart";
        }

        Cart cart = getOrCreateCart(session);

        try {
            cartService.updateQuantity(
                    cart,
                    itemId,
                    quantityOpt.get());

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã cập nhật số lượng sản phẩm trong giỏ hàng.");

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());
        }

        return "redirect:/cart";
    }

    @PostMapping("/remove")
    public String removeItem(
            @RequestParam(name = "itemId", required = false)
            String itemId,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Cart cart = getOrCreateCart(session);

        try {
            cartService.removeItem(cart, itemId);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã xóa sản phẩm khỏi giỏ hàng.");

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());
        }

        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clearCart(
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Cart cart = getOrCreateCart(session);

        cartService.clear(cart);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Đã xóa toàn bộ sản phẩm trong giỏ hàng.");

        return "redirect:/cart";
    }

    /**
     * Endpoint tuong thich voi luong checkout cu.
     *
     * Luong thanh toan chinh hien tai su dung GET /checkout
     * de hien thi trang xac nhan truoc khi thanh toan.
     */
    @PostMapping("/checkout")
    public String legacyCheckout(
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Cart cart = getOrCreateCart(session);

        if (cart.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Giỏ hàng đang trống, vui lòng thêm sản phẩm trước khi xác nhận bán hàng.");

            return "redirect:/cart";
        }

        redirectAttributes.addFlashAttribute(
                "infoMessage",
                "Chức năng xác nhận bán hàng đã được chuyển sang trang thanh toán (Lượt 4). Vui lòng tiếp tục tại trang checkout.");

        return "redirect:/cart";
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

    private Optional<ProductIdentifier> parseProductIdentifier(
            String rawId) {

        if (rawId == null || rawId.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(
                    ProductIdentifier.of(rawId.trim()));

        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private Optional<Integer> parsePositiveInteger(
            String rawQuantity,
            RedirectAttributes redirectAttributes,
            String invalidMessage) {

        if (rawQuantity == null || rawQuantity.isBlank()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    invalidMessage);

            return Optional.empty();
        }

        String trimmed = rawQuantity.trim();

        if (!trimmed.matches("^[0-9]+$")) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    invalidMessage);

            return Optional.empty();
        }

        try {
            int value = Integer.parseInt(trimmed);

            if (value <= 0) {
                redirectAttributes.addFlashAttribute(
                        "errorMessage",
                        invalidMessage);

                return Optional.empty();
            }

            return Optional.of(value);

        } catch (NumberFormatException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Số lượng vượt quá giới hạn cho phép.");
            return Optional.empty();
        }
    }

    private String resolveSafeRedirect(String redirectTo) {

        if (redirectTo == null || redirectTo.isBlank()) {
            return "/products";
        }

        String trimmed = redirectTo.trim();

        if (trimmed.startsWith("/products")
                && !trimmed.startsWith("//")
                && !trimmed.contains("\r")
                && !trimmed.contains("\n")) {

            return trimmed;
        }

        return "/products";
    }
}
