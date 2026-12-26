
package vn.edu.qnu.furniture.web;

import java.util.List;
import java.util.Optional;

import org.salespointframework.catalog.Product.ProductIdentifier;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.inventory.StockReceipt;
import vn.edu.qnu.furniture.inventory.StockService;

@Controller
@RequestMapping("/inventory")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    /**
     * FR-05: Xem danh sách tồn kho.
     * Manager và Employee đều được truy cập.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String showInventory(
            Authentication authentication,
            Model model) {

        boolean manager = hasManagerRole(authentication);

        List<FurnitureProduct> products =
                stockService.findProductsForInventory(manager);

        model.addAttribute("products", products);
        model.addAttribute("stockMap", stockService.getStockMap(products));
        model.addAttribute("isManager", manager);

        return "inventory/list";
    }

    /**
     * FR-06: Hiển thị trang nhập kho và lịch sử nhập.
     * Chỉ Manager được truy cập.
     */
    @GetMapping("/import")
    @PreAuthorize("hasRole('MANAGER')")
    public String showImportPage(Model model) {

        List<FurnitureProduct> products =
                stockService.findProductsForInventory(true);

        model.addAttribute("products", products);
        model.addAttribute("receipts", stockService.findAllReceipts());

        return "inventory/import";
    }

    /**
     * FR-06: Thực hiện nhập kho.
     * Chỉ Manager được phép thực hiện.
     */
    @PostMapping("/import")
    @PreAuthorize("hasRole('MANAGER')")
    public String importStock(
            @RequestParam(name = "productId", required = false)
            String rawProductId,

            @RequestParam(name = "quantity", required = false)
            String rawQuantity,

            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        Optional<ProductIdentifier> productId =
                parseProductIdentifier(rawProductId);

        if (productId.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Sản phẩm không hợp lệ hoặc chưa được chọn.");

            return "redirect:/inventory/import";
        }

        // BR-13: Số lượng phải là số nguyên dương.
        if (rawQuantity == null
                || !rawQuantity.trim().matches("[0-9]+")) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Số lượng nhập phải là số nguyên dương.");

            return "redirect:/inventory/import";
        }

        int quantity;

        try {
            quantity = Integer.parseInt(rawQuantity.trim());
        } catch (NumberFormatException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Số lượng nhập vượt quá giới hạn cho phép.");

            return "redirect:/inventory/import";
        }

        if (quantity <= 0) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Số lượng nhập phải lớn hơn 0.");

            return "redirect:/inventory/import";
        }

        try {
            StockReceipt receipt = stockService.importStock(
                    productId.get(),
                    quantity,
                    authentication.getName());

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Nhập kho thành công "
                            + quantity
                            + " sản phẩm "
                            + receipt.getProduct().getName()
                            + ".");

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage());
        }

        return "redirect:/inventory/import";
    }

    private boolean hasManagerRole(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_MANAGER"));
    }

    private Optional<ProductIdentifier> parseProductIdentifier(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(ProductIdentifier.of(rawId.trim()));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}
