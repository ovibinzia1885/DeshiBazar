package com.deshibazar.shop.controller.admin;

import com.deshibazar.shop.controller.FormErrors;
import com.deshibazar.shop.dto.ProductForm;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;

@Controller
@RequestMapping("/admin/products")
public class AdminProductController {

    private final ProductService productService;

    public AdminProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    String list(@RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("products", productService.adminList(q, page));
        model.addAttribute("q", q);
        return "admin/products";
    }

    @GetMapping("/new")
    String createForm(Model model) {
        model.addAttribute("productForm", new ProductForm());
        return "admin/product-form";
    }

    @PostMapping
    String create(@Valid @ModelAttribute ProductForm productForm, BindingResult result,
                  @RequestParam(name = "files", required = false) List<MultipartFile> files, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                productService.create(productForm, files);
                redirect.addFlashAttribute("success", "The product was created");
                return "redirect:/admin/products";
            } catch (ShopException e) {
                FormErrors.add(result, e);
            }
        }
        return "admin/product-form";
    }

    @GetMapping("/{id}")
    String editForm(@PathVariable Long id, Model model) {
        model.addAttribute("productForm", productService.form(id));
        model.addAttribute("product", productService.get(id));
        return "admin/product-form";
    }

    @PostMapping("/{id}")
    String update(@PathVariable Long id, @Valid @ModelAttribute ProductForm productForm, BindingResult result,
                  @RequestParam(name = "files", required = false) List<MultipartFile> files, Model model,
                  RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                productService.update(id, productForm, files);
                redirect.addFlashAttribute("success", "The product was saved");
                return "redirect:/admin/products";
            } catch (ShopException e) {
                FormErrors.add(result, e);
            }
        }
        model.addAttribute("product", productService.get(id));
        return "admin/product-form";
    }

    @PostMapping("/{id}/stock")
    String updateStock(@PathVariable Long id, @RequestParam(required = false) BigDecimal stock, RedirectAttributes redirect) {
        try {
            productService.updateStock(id, stock);
            redirect.addFlashAttribute("success", "The stock was saved");
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/products";
    }

    @PostMapping("/{id}/delete")
    String delete(@PathVariable Long id, RedirectAttributes redirect) {
        productService.delete(id);
        redirect.addFlashAttribute("success", "The product was deleted");
        return "redirect:/admin/products";
    }
}
