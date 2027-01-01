package vn.edu.qnu.furniture.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.salespointframework.order.Order.OrderIdentifier;
import org.salespointframework.useraccount.UserAccount;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.edu.qnu.furniture.accounts.AccountService;
import vn.edu.qnu.furniture.accounts.Roles;
import vn.edu.qnu.furniture.sales.OrderQueryService;
import vn.edu.qnu.furniture.sales.OrderQueryService.OrderDetailView;
import vn.edu.qnu.furniture.sales.OrderQueryService.OrderSummaryView;

/**
 * Controller dieu phoi chuc nang tra cuu lich su don hang & loc theo khoang
 * ngay (FR-12, EX-01, BR-09).
 * Chi dieu phoi du lieu giua giao dien Thymeleaf va OrderQueryService (NFR-05).
 */
@Controller
@RequestMapping("/orders")
public class OrderController {

    private final OrderQueryService orderQueryService;
    private final AccountService accountService;

    public OrderController(OrderQueryService orderQueryService,
            AccountService accountService) {
        this.orderQueryService = orderQueryService;
        this.accountService = accountService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String listOrders(@RequestParam(name = "fromDate", required = false) String rawFromDate,
            @RequestParam(name = "toDate", required = false) String rawToDate,
            Authentication authentication,
            Model model) {
        String activeMenu = hasManagerRole(authentication) ? "orders-all" : "orders";
        return renderOrderList(rawFromDate, rawToDate, authentication, model, activeMenu, "/orders");
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('MANAGER')")
    public String listAllOrders(@RequestParam(name = "fromDate", required = false) String rawFromDate,
            @RequestParam(name = "toDate", required = false) String rawToDate,
            Authentication authentication,
            Model model) {
        return renderOrderList(rawFromDate, rawToDate, authentication, model, "orders-all", "/orders/all");
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String orderDetail(@PathVariable("id") String rawId,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {
        UserAccount viewer = resolveViewer(authentication);

        Optional<OrderIdentifier> orderIdOpt = parseOrderIdentifier(rawId);
        if (orderIdOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng.");
            return "redirect:/orders";
        }

        try {
            // AccessDeniedException (neu EMPLOYEE mo URL don nguoi khac) duoc de Spring
            // Security xu ly tra HTTP 403
            OrderDetailView detail = orderQueryService.findOrderDetailView(orderIdOpt.get(), viewer);
            model.addAttribute("order", detail);
            model.addAttribute("activeMenu", hasManagerRole(authentication) ? "orders-all" : "orders");
            model.addAttribute("backUrl", hasManagerRole(authentication) ? "/orders/all" : "/orders");
            return "orders/detail";
        } catch (NoSuchElementException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy đơn hàng.");
            return "redirect:/orders";
        }
    }

    private String renderOrderList(String rawFromDate,
            String rawToDate,
            Authentication authentication,
            Model model,
            String activeMenu,
            String filterAction) {
        UserAccount viewer = resolveViewer(authentication);
        String trimmedFrom = rawFromDate == null ? "" : rawFromDate.trim();
        String trimmedTo = rawToDate == null ? "" : rawToDate.trim();

        model.addAttribute("activeMenu", activeMenu);
        model.addAttribute("filterAction", filterAction);
        model.addAttribute("fromDate", trimmedFrom);
        model.addAttribute("toDate", trimmedTo);
        model.addAttribute("hasDateFilter", !trimmedFrom.isEmpty() || !trimmedTo.isEmpty());

        LocalDate fromDate;
        LocalDate toDate;
        try {
            fromDate = parseDate(trimmedFrom, "Ngày bắt đầu");
            toDate = parseDate(trimmedTo, "Ngày kết thúc");
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("orders", Collections.emptyList());
            return "orders/list";
        }

        try {
            List<OrderSummaryView> orders = orderQueryService.findOrderSummaries(viewer, fromDate, toDate);
            model.addAttribute("orders", orders);
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("orders", Collections.emptyList());
        }

        return "orders/list";
    }

    private UserAccount resolveViewer(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new IllegalStateException("Không xác định được tài khoản đang đăng nhập.");
        }
        return accountService.findByUsername(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Không tìm thấy tài khoản hiện hành."));
    }

    private LocalDate parseDate(String raw, String fieldLabel) {
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(raw);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(fieldLabel + " không đúng định dạng ngày (yyyy-MM-dd).");
        }
    }

    private Optional<OrderIdentifier> parseOrderIdentifier(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(OrderIdentifier.of(rawId.trim()));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    private boolean hasManagerRole(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_" + Roles.MANAGER_NAME));
    }
}
