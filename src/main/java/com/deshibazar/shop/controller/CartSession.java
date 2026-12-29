package com.deshibazar.shop.controller;

import com.deshibazar.shop.config.ShopUser;
import com.deshibazar.shop.service.CartOwner;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.util.UUID;

/** Finds out whose cart a request is about. A guest's cart is known by a token in the session. */
public final class CartSession {

    private static final String TOKEN = "guestCartToken";

    private CartSession() {
    }

    public static CartOwner owner(ShopUser user, HttpServletRequest request) {
        if (user != null) {
            return new CartOwner(user.getId(), null);
        }
        HttpSession session = request.getSession(false);
        return new CartOwner(null, session == null ? null : (String) session.getAttribute(TOKEN));
    }

    /** Like owner, but gives a new guest a token, for when something is put in the cart. */
    public static CartOwner ownerForAdding(ShopUser user, HttpServletRequest request) {
        CartOwner owner = owner(user, request);
        if (owner.userId() == null && owner.guestToken() == null) {
            String token = UUID.randomUUID().toString();
            request.getSession().setAttribute(TOKEN, token);
            return new CartOwner(null, token);
        }
        return owner;
    }

    public static String takeToken(HttpSession session) {
        String token = (String) session.getAttribute(TOKEN);
        session.removeAttribute(TOKEN);
        return token;
    }
}
