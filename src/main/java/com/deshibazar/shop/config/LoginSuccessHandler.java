package com.deshibazar.shop.config;

import com.deshibazar.shop.controller.CartSession;
import com.deshibazar.shop.service.CartService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/** Merges the guest cart, then goes to the page the user asked for, or to the dashboard for an admin. */
@Component
public class LoginSuccessHandler extends SavedRequestAwareAuthenticationSuccessHandler {

    private final CartService cartService;

    public LoginSuccessHandler(CartService cartService) {
        this.cartService = cartService;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws ServletException, IOException {
        ShopUser user = (ShopUser) authentication.getPrincipal();
        cartService.merge(CartSession.takeToken(request.getSession()), user.getId());
        super.onAuthenticationSuccess(request, response, authentication);
    }

    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) {
        return ((ShopUser) authentication.getPrincipal()).isAdmin() ? "/admin" : "/";
    }
}
