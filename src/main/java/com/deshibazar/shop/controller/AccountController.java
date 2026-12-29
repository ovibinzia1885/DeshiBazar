package com.deshibazar.shop.controller;

import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.dto.CustomerView;
import com.deshibazar.shop.dto.PasswordForm;
import com.deshibazar.shop.dto.ProfileForm;
import com.deshibazar.shop.dto.RegistrationForm;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AccountController {

    private final UserService userService;

    public AccountController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/login")
    String login(@AuthenticationPrincipal ShopUser user) {
        return user == null ? "account/login" : "redirect:/";
    }

    @GetMapping("/register")
    String register(@AuthenticationPrincipal ShopUser user, Model model) {
        model.addAttribute("registrationForm", new RegistrationForm());
        return user == null ? "account/register" : "redirect:/";
    }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute RegistrationForm registrationForm, BindingResult result,
                    RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                userService.register(registrationForm);
                redirect.addFlashAttribute("success", "Your account is ready. Please sign in.");
                return "redirect:/login";
            } catch (ShopException e) {
                FormErrors.add(result, e);
            }
        }
        return "account/register";
    }

    @GetMapping("/profile")
    String profile(@AuthenticationPrincipal ShopUser user, Model model) {
        CustomerView customer = userService.get(user.getId());
        ProfileForm form = new ProfileForm();
        form.setName(customer.name());
        form.setPhone(customer.phone());
        form.setAddress(customer.address());
        model.addAttribute("profileForm", form);
        model.addAttribute("passwordForm", new PasswordForm());
        return "account/profile";
    }

    @PostMapping("/profile")
    String updateProfile(@Valid @ModelAttribute ProfileForm profileForm, BindingResult result,
                         @AuthenticationPrincipal ShopUser user, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("passwordForm", new PasswordForm());
            return "account/profile";
        }
        userService.updateProfile(user.getId(), profileForm);
        user.setDisplayName(profileForm.getName().strip());
        redirect.addFlashAttribute("success", "Your details were saved");
        return "redirect:/profile";
    }

    @PostMapping("/profile/password")
    String changePassword(@Valid @ModelAttribute PasswordForm passwordForm, BindingResult result,
                          @AuthenticationPrincipal ShopUser user, Model model, RedirectAttributes redirect) {
        if (!result.hasErrors()) {
            try {
                userService.changePassword(user.getId(), passwordForm);
                redirect.addFlashAttribute("success", "Your password was changed");
                return "redirect:/profile";
            } catch (ShopException e) {
                FormErrors.add(result, e);
            }
        }
        CustomerView customer = userService.get(user.getId());
        ProfileForm form = new ProfileForm();
        form.setName(customer.name());
        form.setPhone(customer.phone());
        form.setAddress(customer.address());
        model.addAttribute("profileForm", form);
        return "account/profile";
    }
}
