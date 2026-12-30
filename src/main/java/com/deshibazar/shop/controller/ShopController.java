package com.deshibazar.shop.controller;

import java.time.Duration;
import com.deshibazar.shop.config.ShopProperties;
import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.Requests;
import com.deshibazar.shop.dto.Views.*;
import com.deshibazar.shop.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/** Everything that also works without signing in, except the cart. */
@RestController
@RequestMapping("/api")
public class ShopController {

    private final ProductService productService;
    private final CatalogService catalogService;
    private final ReviewService reviewService;
    private final AdvisorService advisorService;
    private final CartService cartService;
    private final UserService userService;
    private final ShopProperties properties;
    private final RateLimiter limits;

    public ShopController(ProductService productService, CatalogService catalogService, ReviewService reviewService,
                          AdvisorService advisorService, CartService cartService, UserService userService, ShopProperties properties,
                          RateLimiter limits) {
        this.productService = productService;
        this.catalogService = catalogService;
        this.reviewService = reviewService;
        this.advisorService = advisorService;
        this.cartService = cartService;
        this.userService = userService;
        this.properties = properties;
        this.limits = limits;
    }

    @GetMapping("/session")
    SessionView session(@AuthenticationPrincipal ShopUser user, HttpServletRequest request) {
        return new SessionView(user == null ? null : userService.find(user.getId()).orElse(null),
                cartService.count(CartSession.owner(user, request)), properties.google().configured());
    }

    @GetMapping("/catalog")
    CatalogView catalog() {
        return catalogService.catalog();
    }

    @GetMapping("/home")
    HomeView home() {
        return productService.home();
    }

    @GetMapping("/products")
    PageView<ProductCard> products(@RequestParam(required = false) String category, @RequestParam(required = false) Long type,
                                   @RequestParam(required = false) String q, @RequestParam(required = false) BigDecimal min,
                                   @RequestParam(required = false) BigDecimal max, @RequestParam(required = false) String sort,
                                   @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return productService.search(new ProductService.Filter(category, type, q, min, max, sort), page, size);
    }

    @GetMapping("/products/{id}")
    ProductDetail product(@PathVariable Long id) {
        return productService.get(id);
    }

    @GetMapping("/products/{id}/related")
    List<ProductCard> related(@PathVariable Long id) {
        return productService.related(id);
    }

    @GetMapping("/products/{id}/reviews")
    ReviewsView reviews(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, @AuthenticationPrincipal ShopUser user) {
        return reviewService.list(id, user == null ? null : user.getId(), page);
    }

    @PostMapping("/advisor")
    AdviceView advise(@Valid @RequestBody Requests.Question question, @AuthenticationPrincipal ShopUser user, HttpServletRequest request) {
        return advisorService.advise(question.query().strip(), user == null ? request.getRemoteAddr() : "user " + user.getId());
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    void register(@Valid @RequestBody Requests.Registration data, HttpServletRequest request) {
        limits.use("register " + request.getRemoteAddr(), 10, Duration.ofHours(1));
        userService.register(data);
    }
}
