package com.deshibazar.shop.controller;

import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.entity.Category;
import com.deshibazar.shop.service.CartService;
import com.deshibazar.shop.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.propertyeditors.CustomNumberEditor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.math.BigDecimal;
import java.util.List;

/** What the header needs on every page. Error pages are not included, so they work without the database. */
@ControllerAdvice(basePackageClasses = GlobalModel.class)
public class GlobalModel {

    private final ProductService productService;
    private final CartService cartService;

    public GlobalModel(ProductService productService, CartService cartService) {
        this.productService = productService;
        this.cartService = cartService;
    }

    @InitBinder
    void emptyNumbersAreNull(WebDataBinder binder) {
        binder.registerCustomEditor(BigDecimal.class, new CustomNumberEditor(BigDecimal.class, true));
    }

    @ModelAttribute("navCategories")
    List<Category> navCategories() {
        return productService.categories();
    }

    @ModelAttribute("cartCount")
    long cartCount(@AuthenticationPrincipal ShopUser user, HttpServletRequest request) {
        return cartService.count(CartSession.owner(user, request));
    }

    @ModelAttribute("currentUser")
    ShopUser currentUser(@AuthenticationPrincipal ShopUser user) {
        return user;
    }
}
