package com.deshibazar.shop.controller;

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

    public AccountController(UserService userService, AddressService addressService, ReviewService reviewService,
                             SupportService supportService) {
        this.userService = userService;
        this.addressService = addressService;
        this.reviewService = reviewService;
        this.supportService = supportService;
    }

    @PutMapping("/profile")
    void updateProfile(@Valid @RequestBody Requests.Profile data, @AuthenticationPrincipal ShopUser user) {
        userService.updateProfile(user.getId(), data);
    }

    @PutMapping("/password")
    void changePassword(@Valid @RequestBody Requests.PasswordChange data, @AuthenticationPrincipal ShopUser user) {
        userService.changePassword(user.getId(), data);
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
        supportService.create(user.getId(), data);
    }
}
