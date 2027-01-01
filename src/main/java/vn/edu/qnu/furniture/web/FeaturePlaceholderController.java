package vn.edu.qnu.furniture.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Xu ly trang tu choi truy cap 403 (/access-denied) cho SecurityConfig (BR-09).
 * Toan bo cac route chuc nang Luot 1..5 da duoc tach sang ProductController,
 * StockController, CartController, CheckoutController va OrderController.
 */
@Controller
public class FeaturePlaceholderController {

    @RequestMapping("/access-denied")
    public String accessDenied(HttpServletRequest request,
                               HttpServletResponse response,
                               Model model) {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);

        Object originalUri = request.getAttribute("jakarta.servlet.forward.request_uri");
        model.addAttribute(
                "requestedUri",
                originalUri != null ? originalUri.toString() : request.getRequestURI()
        );

        return "error/403";
    }
}
