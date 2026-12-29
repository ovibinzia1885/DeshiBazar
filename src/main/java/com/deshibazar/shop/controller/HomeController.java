package com.deshibazar.shop.controller;

import com.deshibazar.shop.service.ProductService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final ProductService productService;

    public HomeController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/")
    String home(Model model) {
        model.addAttribute("featured", productService.featured());
        return "shop/home";
    }
}
