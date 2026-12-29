package com.deshibazar.shop.controller;

import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.CartView;
import com.deshibazar.shop.dto.CheckoutForm;
import com.deshibazar.shop.dto.CustomerView;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.service.CartOwner;
import com.deshibazar.shop.service.CartService;
import com.deshibazar.shop.service.OrderService;
import com.deshibazar.shop.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CheckoutController {

    private final CartService cartService;
    private final OrderService orderService;
    private final UserService userService;

    public CheckoutController(CartService cartService, OrderService orderService, UserService userService) {
        this.cartService = cartService;
        this.orderService = orderService;
        this.userService = userService;
    }

    @GetMapping("/checkout")
    String form(@AuthenticationPrincipal ShopUser user, Model model, RedirectAttributes redirect) {
        CartView cart = cart(user);
        if (!cart.canCheckout()) {
            redirect.addFlashAttribute("error", cart.empty() ? "Your cart is empty"
                    : "Some items are not available any more. Change or remove them first.");
            return "redirect:/cart";
        }
        CustomerView customer = userService.get(user.getId());
        CheckoutForm form = new CheckoutForm();
        form.setRecipientName(customer.name());
        form.setPhone(customer.phone());
        form.setAddress(customer.address());
        model.addAttribute("checkoutForm", form);
        model.addAttribute("cart", cart);
        return "shop/checkout";
    }

    @PostMapping("/checkout")
    String place(@Valid @ModelAttribute CheckoutForm checkoutForm, BindingResult result,
                 @AuthenticationPrincipal ShopUser user, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("cart", cart(user));
            return "shop/checkout";
        }
        try {
            String number = orderService.place(user.getId(), checkoutForm);
            return "redirect:/orders/" + number + "/confirmation";
        } catch (ShopException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/cart";
        }
    }

    @GetMapping("/orders/{number}/confirmation")
    String confirmation(@PathVariable String number, @AuthenticationPrincipal ShopUser user, Model model) {
        model.addAttribute("order", orderService.orderOf(user.getId(), number));
        return "shop/confirmation";
    }

    @GetMapping("/orders")
    String orders(@RequestParam(defaultValue = "0") int page, @AuthenticationPrincipal ShopUser user, Model model) {
        model.addAttribute("orders", orderService.ordersOf(user.getId(), page));
        return "account/orders";
    }

    @GetMapping("/orders/{number}")
    String order(@PathVariable String number, @AuthenticationPrincipal ShopUser user, Model model) {
        model.addAttribute("order", orderService.orderOf(user.getId(), number));
        return "account/order";
    }

    private CartView cart(ShopUser user) {
        return cartService.view(new CartOwner(user.getId(), null));
    }
}
