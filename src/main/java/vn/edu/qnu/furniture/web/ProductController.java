package vn.edu.qnu.furniture.web;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import jakarta.validation.Valid;

import org.salespointframework.catalog.Product.ProductIdentifier;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import vn.edu.qnu.furniture.accounts.Roles;
import vn.edu.qnu.furniture.catalog.AssemblyType;
import vn.edu.qnu.furniture.catalog.BusinessStatus;
import vn.edu.qnu.furniture.catalog.FurnitureCategory;
import vn.edu.qnu.furniture.catalog.FurnitureProduct;
import vn.edu.qnu.furniture.catalog.ProductForm;
import vn.edu.qnu.furniture.catalog.ProductService;

/**
 * Controller dieu phoi cac chuc nang xem, tim kiem va quan ly san pham noi that.
 */
@Controller
@RequestMapping("/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String listProducts(
            @RequestParam(name = "keyword", required = false)
            String keyword,

            @RequestParam(name = "category", required = false)
            FurnitureCategory category,

            @RequestParam(name = "minLength", required = false)
            Integer minLength,

            @RequestParam(name = "maxLength", required = false)
            Integer maxLength,

            @RequestParam(name = "minWidth", required = false)
            Integer minWidth,

            @RequestParam(name = "maxWidth", required = false)
            Integer maxWidth,

            @RequestParam(name = "minHeight", required = false)
            Integer minHeight,

            @RequestParam(name = "maxHeight", required = false)
            Integer maxHeight,

            Authentication authentication,
            Model model) {

        boolean manager = hasManagerRole(authentication);

        List<FurnitureProduct> products;

        try {
            products = productService.searchProducts(
                    keyword,
                    category,
                    manager,
                    minLength,
                    maxLength,
                    minWidth,
                    maxWidth,
                    minHeight,
                    maxHeight
            );
        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());

            // Neu khoang kich thuoc khong hop le,
            // van hien thi ket qua tim kiem co ban.
            products = productService.searchProducts(
                    keyword,
                    category,
                    manager
            );
        }

        Map<String, Long> stockMap =
                productService.getStockMap(products);

        model.addAttribute("products", products);
        model.addAttribute("stockMap", stockMap);

        model.addAttribute(
                "keyword",
                keyword == null ? "" : keyword.trim()
        );

        model.addAttribute("selectedCategory", category);
        model.addAttribute("categories", FurnitureCategory.values());

        model.addAttribute("minLength", minLength);
        model.addAttribute("maxLength", maxLength);
        model.addAttribute("minWidth", minWidth);
        model.addAttribute("maxWidth", maxWidth);
        model.addAttribute("minHeight", minHeight);
        model.addAttribute("maxHeight", maxHeight);

        return "products/list";
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'EMPLOYEE')")
    public String productDetail(
            @PathVariable("id") String rawId,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        boolean manager = hasManagerRole(authentication);

        Optional<FurnitureProduct> productOpt =
                parseProductIdentifier(rawId)
                        .flatMap(id ->
                                productService.findByIdForRole(id, manager)
                        );

        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Sản phẩm không tồn tại hoặc đã ngừng kinh doanh."
            );

            return "redirect:/products";
        }

        FurnitureProduct product = productOpt.get();

        model.addAttribute("product", product);
        model.addAttribute(
                "stockQuantity",
                productService.getStockQuantity(product)
        );

        return "products/detail";
    }

    @GetMapping("/manage")
    @PreAuthorize("hasRole('MANAGER')")
    public String manageProducts(
            @RequestParam(name = "keyword", required = false)
            String keyword,

            @RequestParam(name = "category", required = false)
            FurnitureCategory category,

            Model model) {

        List<FurnitureProduct> products =
                productService.searchProducts(keyword, category, true);

        Map<String, Long> stockMap =
                productService.getStockMap(products);

        model.addAttribute("products", products);
        model.addAttribute("stockMap", stockMap);

        model.addAttribute(
                "keyword",
                keyword == null ? "" : keyword.trim()
        );

        model.addAttribute("selectedCategory", category);
        model.addAttribute("categories", FurnitureCategory.values());

        return "products/manage";
    }

    @GetMapping("/manage/new")
    @PreAuthorize("hasRole('MANAGER')")
    public String showCreateForm(Model model) {
        if (!model.containsAttribute("productForm")) {
            model.addAttribute("productForm", new ProductForm());
        }

        populateFormOptions(model, false, null);

        return "products/form";
    }

    @PostMapping("/manage/new")
    @PreAuthorize("hasRole('MANAGER')")
    public String createProduct(
            @Valid @ModelAttribute("productForm") ProductForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            populateFormOptions(model, false, null);
            return "products/form";
        }

        try {
            FurnitureProduct created =
                    productService.createProduct(form);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã thêm sản phẩm '" + created.getName()
                            + "' (mã " + created.getProductCode()
                            + ") với tồn kho ban đầu bằng 0."
            );

            return "redirect:/products/manage";

        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            populateFormOptions(model, false, null);

            return "products/form";
        }
    }

    @GetMapping("/manage/{id}/edit")
    @PreAuthorize("hasRole('MANAGER')")
    public String showEditForm(
            @PathVariable("id") String rawId,
            Model model,
            RedirectAttributes redirectAttributes) {

        Optional<FurnitureProduct> productOpt =
                parseProductIdentifier(rawId)
                        .flatMap(productService::findById);

        if (productOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Không tìm thấy sản phẩm cần chỉnh sửa."
            );

            return "redirect:/products/manage";
        }

        FurnitureProduct product = productOpt.get();

        if (!model.containsAttribute("productForm")) {
            model.addAttribute(
                    "productForm",
                    ProductForm.fromProduct(product)
            );
        }

        populateFormOptions(
                model,
                true,
                product.getId().toString()
        );

        return "products/form";
    }

    @PostMapping("/manage/{id}/edit")
    @PreAuthorize("hasRole('MANAGER')")
    public String updateProduct(
            @PathVariable("id") String rawId,
            @Valid @ModelAttribute("productForm") ProductForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes) {

        Optional<FurnitureProduct> existingOpt =
                parseProductIdentifier(rawId)
                        .flatMap(productService::findById);

        if (existingOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Không tìm thấy sản phẩm cần cập nhật."
            );

            return "redirect:/products/manage";
        }

        FurnitureProduct existing = existingOpt.get();

        form.setProductCode(existing.getProductCode());

        if (bindingResult.hasErrors()) {
            populateFormOptions(
                    model,
                    true,
                    existing.getId().toString()
            );

            return "products/form";
        }

        try {
            FurnitureProduct updated =
                    productService.updateProduct(existing.getId(), form);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Đã cập nhật thông tin sản phẩm '"
                            + updated.getName()
                            + "' (" + updated.getProductCode() + ")."
            );

            return "redirect:/products/manage";

        } catch (IllegalArgumentException ex) {
            model.addAttribute("errorMessage", ex.getMessage());

            populateFormOptions(
                    model,
                    true,
                    existing.getId().toString()
            );

            return "products/form";
        }
    }

    @PostMapping("/manage/{id}/discontinue")
    @PreAuthorize("hasRole('MANAGER')")
    public String discontinueProduct(
            @PathVariable("id") String rawId,
            RedirectAttributes redirectAttributes) {

        return handleStatusChange(
                rawId,
                BusinessStatus.DISCONTINUED,
                "Đã chuyển sản phẩm sang trạng thái Ngừng kinh doanh.",
                redirectAttributes
        );
    }

    @PostMapping("/manage/{id}/activate")
    @PreAuthorize("hasRole('MANAGER')")
    public String activateProduct(
            @PathVariable("id") String rawId,
            RedirectAttributes redirectAttributes) {

        return handleStatusChange(
                rawId,
                BusinessStatus.ACTIVE,
                "Đã mở kinh doanh lại cho sản phẩm.",
                redirectAttributes
        );
    }

    private String handleStatusChange(
            String rawId,
            BusinessStatus targetStatus,
            String successMessage,
            RedirectAttributes redirectAttributes) {

        Optional<ProductIdentifier> idOpt =
                parseProductIdentifier(rawId);

        if (idOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Mã định danh sản phẩm không hợp lệ."
            );

            return "redirect:/products/manage";
        }

        try {
            productService.changeStatus(idOpt.get(), targetStatus);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    successMessage
            );

        } catch (IllegalArgumentException ex) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    ex.getMessage()
            );
        }

        return "redirect:/products/manage";
    }

    private void populateFormOptions(
            Model model,
            boolean editMode,
            String productId) {

        model.addAttribute("editMode", editMode);
        model.addAttribute("productId", productId);
        model.addAttribute("categories", FurnitureCategory.values());
        model.addAttribute("assemblyTypes", AssemblyType.values());
    }

    private boolean hasManagerRole(Authentication authentication) {
        if (authentication == null) {
            return false;
        }

        return authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals(
                                "ROLE_" + Roles.MANAGER_NAME
                        )
                );
    }

    private Optional<ProductIdentifier> parseProductIdentifier(
            String rawId) {

        if (rawId == null || rawId.isBlank()) {
            return Optional.empty();
        }

        try {
            return Optional.of(
                    ProductIdentifier.of(rawId.trim())
            );

        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}