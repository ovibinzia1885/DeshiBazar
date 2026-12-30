package com.deshibazar.shop.controller;

import java.time.Duration;
import com.deshibazar.shop.service.RateLimiter;
import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.Requests;
import com.deshibazar.shop.dto.Views.OrderView;
import com.deshibazar.shop.dto.Views.PageView;
import com.deshibazar.shop.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final RateLimiter limits;

    public OrderController(OrderService orderService, RateLimiter limits) {
        this.orderService = orderService;
        this.limits = limits;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrderView place(@Valid @RequestBody Requests.Checkout data, @AuthenticationPrincipal ShopUser user) {
        // An order takes stock, so nobody may empty the shop with orders that are never paid.
        limits.use("order " + user.getId(), 10, Duration.ofHours(1));
        return orderService.orderOf(user.getId(), orderService.place(user.getId(), data));
    }

    @GetMapping
    PageView<OrderView> list(@RequestParam(defaultValue = "0") int page, @AuthenticationPrincipal ShopUser user) {
        return orderService.ordersOf(user.getId(), page);
    }

    @GetMapping("/{number}")
    OrderView get(@PathVariable String number, @AuthenticationPrincipal ShopUser user) {
        return orderService.orderOf(user.getId(), number);
    }

    @PostMapping("/{number}/transaction")
    OrderView resubmit(@PathVariable String number, @RequestBody Requests.Transaction data, @AuthenticationPrincipal ShopUser user) {
        orderService.resubmitTransaction(user.getId(), number, data.transactionId());
        return orderService.orderOf(user.getId(), number);
    }

    @PostMapping("/{number}/test-card-payment")
    OrderView testCardPayment(@PathVariable String number, @RequestBody Requests.CardResult data, @AuthenticationPrincipal ShopUser user) {
        orderService.finishTestCardPayment(user.getId(), number, data.success());
        return orderService.orderOf(user.getId(), number);
    }
}
