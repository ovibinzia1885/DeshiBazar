package com.deshibazar.shop.config;

import com.deshibazar.shop.exception.TooManyRequestsException;
import com.deshibazar.shop.service.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Locale;

/** Stops very large requests and password guessing before they cost the shop any work. */
class RequestGuard extends OncePerRequestFilter {

    interface Refusal {
        void send(HttpServletResponse response, HttpStatus status, String message) throws IOException;
    }

    static final String LOGIN_URL = "/api/auth/login";
    private static final int MAX_BODY = 100_000;
    private static final int TRIES_PER_LOGIN = 5;
    private static final int WRONG_TRIES_PER_ADDRESS = 30;
    private static final Duration PERIOD = Duration.ofMinutes(15);

    private final RateLimiter limits;
    private final Refusal refusal;

    RequestGuard(RateLimiter limits, Refusal refusal) {
        this.limits = limits;
        this.refusal = refusal;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        // Only product pictures are large. Without the token header Spring would read the whole body to look for it.
        boolean upload = request.getRequestURI().startsWith("/api/admin/products") && request.getHeader("X-XSRF-TOKEN") != null;
        if (!upload && (request.getContentLengthLong() > MAX_BODY || request.getHeader("Transfer-Encoding") != null)) {
            refusal.send(response, HttpStatus.PAYLOAD_TOO_LARGE, "This request is too large");
            return;
        }
        if (isLogin(request) && (limits.isUsedUp(addressKey(request), WRONG_TRIES_PER_ADDRESS)
                || !limits.tryUse(loginKey(request), TRIES_PER_LOGIN, PERIOD))) {
            refusal.send(response, HttpStatus.TOO_MANY_REQUESTS, TooManyRequestsException.MESSAGE);
            return;
        }
        chain.doFilter(request, response);
    }

    void loginSucceeded(HttpServletRequest request) {
        limits.reset(loginKey(request));
    }

    void loginFailed(HttpServletRequest request) {
        limits.tryUse(addressKey(request), WRONG_TRIES_PER_ADDRESS, PERIOD);
    }

    private static boolean isLogin(HttpServletRequest request) {
        return "POST".equals(request.getMethod()) && LOGIN_URL.equals(request.getRequestURI());
    }

    /** With the address, so that a stranger cannot lock somebody out of their account. */
    private static String loginKey(HttpServletRequest request) {
        String login = request.getParameter("login");
        String text = login == null ? "" : login.strip().toLowerCase(Locale.ROOT);
        return "login " + request.getRemoteAddr() + " " + text.substring(0, Math.min(150, text.length()));
    }

    private static String addressKey(HttpServletRequest request) {
        return "wrong login " + request.getRemoteAddr();
    }
}
