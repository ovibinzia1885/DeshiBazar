package com.deshibazar.shop.controller;

import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionInformation;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import com.deshibazar.shop.service.RateLimiter;
import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.Requests;
import com.deshibazar.shop.dto.Views.AddressView;
import com.deshibazar.shop.dto.Views.SupportView;
import com.deshibazar.shop.service.AddressService;
import com.deshibazar.shop.service.ReviewService;
import com.deshibazar.shop.service.SupportService;
import com.deshibazar.shop.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Profile, address book, reviews and requests of the signed-in customer. */
@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final UserService userService;
    private final AddressService addressService;
    private final ReviewService reviewService;
    private final SupportService supportService;
    private final RateLimiter limits;
    private final SessionRegistry sessions;

    public AccountController(UserService userService, AddressService addressService, ReviewService reviewService,
                             SupportService supportService, RateLimiter limits, SessionRegistry sessions) {
        this.userService = userService;
        this.addressService = addressService;
        this.reviewService = reviewService;
        this.supportService = supportService;
        this.limits = limits;
        this.sessions = sessions;
    }

    @PutMapping("/profile")
    void updateProfile(@Valid @RequestBody Requests.Profile data, @AuthenticationPrincipal ShopUser user) {
        userService.updateProfile(user.getId(), data);
    }

    @PutMapping("/password")
    void changePassword(@Valid @RequestBody Requests.PasswordChange data, @AuthenticationPrincipal ShopUser user, HttpServletRequest request) {
        limits.use("password " + user.getId(), 10, Duration.ofHours(1));
        userService.changePassword(user.getId(), data);
        // Whoever knew the old password is signed out on all other devices.
        sessions.getAllPrincipals().stream().filter(p -> p instanceof ShopUser other && other.getId().equals(user.getId()))
                .flatMap(p -> sessions.getAllSessions(p, false).stream())
                .filter(s -> !s.getSessionId().equals(request.getSession().getId())).forEach(SessionInformation::expireNow);
    }

    @GetMapping("/addresses")
    List<AddressView> addresses(@AuthenticationPrincipal ShopUser user) {
        return addressService.list(user.getId());
    }

    @PostMapping("/addresses")
    AddressView addAddress(@Valid @RequestBody Requests.AddressData data, @AuthenticationPrincipal ShopUser user) {
        return addressService.add(user.getId(), data);
    }

    @PutMapping("/addresses/{id}")
    AddressView updateAddress(@PathVariable Long id, @Valid @RequestBody Requests.AddressData data, @AuthenticationPrincipal ShopUser user) {
        return addressService.update(user.getId(), id, data);
    }

    @DeleteMapping("/addresses/{id}")
    void deleteAddress(@PathVariable Long id, @AuthenticationPrincipal ShopUser user) {
        addressService.delete(user.getId(), id);
    }

    @PutMapping("/reviews/{productId}")
    void review(@PathVariable Long productId, @Valid @RequestBody Requests.ReviewData data, @AuthenticationPrincipal ShopUser user) {
        reviewService.save(productId, user.getId(), data);
    }

    @GetMapping("/support")
    List<SupportView> support(@AuthenticationPrincipal ShopUser user) {
        return supportService.listOf(user.getId());
    }

    @PostMapping("/support")
    void createSupport(@Valid @RequestBody Requests.Support data, @AuthenticationPrincipal ShopUser user) {
        limits.use("support " + user.getId(), 10, Duration.ofHours(1));
        supportService.create(user.getId(), data);
    }
}
