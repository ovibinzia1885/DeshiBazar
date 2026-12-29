package com.deshibazar.shop.controller;

import com.deshibazar.shop.dto.ProductFilter;
import com.deshibazar.shop.dto.ProductView;
import com.deshibazar.shop.entity.Category;
import com.deshibazar.shop.service.ProductService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;

@Controller
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/products")
    String all(@RequestParam(required = false) String q, @RequestParam(required = false) String min,
               @RequestParam(required = false) String max, @RequestParam(required = false) String sort,
               @RequestParam(defaultValue = "0") int page, Model model) {
        return list(null, q, min, max, sort, page, model);
    }

    @GetMapping("/category/{slug}")
    String category(@PathVariable String slug, @RequestParam(required = false) String q,
                    @RequestParam(required = false) String min, @RequestParam(required = false) String max,
                    @RequestParam(required = false) String sort, @RequestParam(defaultValue = "0") int page, Model model) {
        return list(productService.categoryBySlug(slug), q, min, max, sort, page, model);
    }

    @GetMapping("/product/{id}")
    String detail(@PathVariable Long id, Model model) {
        ProductView product = productService.get(id);
        model.addAttribute("product", product);
        model.addAttribute("related", productService.related(id));
        return "shop/product";
    }

    private String list(Category category, String q, String min, String max, String sort, int page, Model model) {
        ProductFilter filter = new ProductFilter(q, price(min), price(max), sort);
        Page<ProductView> products = productService.search(category == null ? null : category.getId(), filter, page);
        model.addAttribute("category", category);
        model.addAttribute("path", category == null ? "/products" : "/category/" + category.getSlug());
        model.addAttribute("filter", filter);
        model.addAttribute("products", products);
        return "shop/list";
    }

    /** A price that cannot be read is ignored, as if the field were empty. */
    private static BigDecimal price(String text) {
        return text != null && text.strip().matches("\\d{1,9}(\\.\\d{1,2})?") ? new BigDecimal(text.strip()) : null;
    }
}
