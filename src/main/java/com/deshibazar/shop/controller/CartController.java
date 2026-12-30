package com.deshibazar.shop.controller;

import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.Requests;
import com.deshibazar.shop.dto.Views.CartView;
import com.deshibazar.shop.service.CartOwner;
import com.deshibazar.shop.service.CartService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** Every change answers with the new cart. */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    CartView cart(@AuthenticationPrincipal ShopUser user, HttpServletRequest request) {
        return cartService.view(CartSession.owner(user, request));
    }

    @PostMapping
    CartView add(@Valid @RequestBody Requests.CartAdd data, @AuthenticationPrincipal ShopUser user, HttpServletRequest request) {
        CartOwner owner = CartSession.ownerForAdding(user, request);
        cartService.add(owner, data);
        return cartService.view(owner);
    }

    @PutMapping("/{id}")
    CartView change(@PathVariable Long id, @RequestBody Requests.Quantity data, @AuthenticationPrincipal ShopUser user,
                    HttpServletRequest request) {
        CartOwner owner = CartSession.owner(user, request);
        cartService.changeQuantity(owner, id, data.quantity());
        return cartService.view(owner);
    }

    @DeleteMapping("/{id}")
    CartView remove(@PathVariable Long id, @AuthenticationPrincipal ShopUser user, HttpServletRequest request) {
        CartOwner owner = CartSession.owner(user, request);
        cartService.remove(owner, id);
        return cartService.view(owner);
    }
}
