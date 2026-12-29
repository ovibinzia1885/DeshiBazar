package com.deshibazar.shop.controller;

import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.AddToCartForm;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    String cart(@AuthenticationPrincipal ShopUser user, HttpServletRequest request, Model model) {
        model.addAttribute("cart", cartService.view(CartSession.owner(user, request)));
        return "shop/cart";
    }

    @PostMapping("/add")
    String add(AddToCartForm form, @RequestParam(required = false) String buyNow,
               @AuthenticationPrincipal ShopUser user, HttpServletRequest request, RedirectAttributes redirect) {
        try {
            cartService.add(CartSession.ownerForAdding(user, request), form);
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/product/" + form.productId();
        }
        if (buyNow != null) {
            return "redirect:/checkout";
        }
        redirect.addFlashAttribute("added", true);
        return "redirect:/product/" + form.productId();
    }

    @PostMapping("/items/{id}")
    String change(@PathVariable Long id, @RequestParam int quantity, @AuthenticationPrincipal ShopUser user,
                  HttpServletRequest request, RedirectAttributes redirect) {
        try {
            cartService.changeQuantity(CartSession.owner(user, request), id, quantity);
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/items/{id}/remove")
    String remove(@PathVariable Long id, @AuthenticationPrincipal ShopUser user, HttpServletRequest request,
                  RedirectAttributes redirect) {
        try {
            cartService.remove(CartSession.owner(user, request), id);
            redirect.addFlashAttribute("success", "The item was removed");
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }
}
