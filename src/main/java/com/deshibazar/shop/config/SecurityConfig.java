package com.deshibazar.shop.config;

import com.deshibazar.shop.controller.CartSession;
import com.deshibazar.shop.dto.Views.ErrorView;
import com.deshibazar.shop.service.CartService;
import com.deshibazar.shop.service.RateLimiter;
import com.deshibazar.shop.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionRegistryImpl;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.session.HttpSessionEventPublisher;
import org.springframework.security.web.header.writers.CrossOriginOpenerPolicyHeaderWriter.CrossOriginOpenerPolicy;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfTokenRequestAttributeHandler;

import java.io.IOException;
import java.util.Map;

@Configuration
public class SecurityConfig {

    // Inline styles are needed by the pop-up components of the frontend.
    private static final String CONTENT_SECURITY_POLICY = "default-src 'self'; img-src 'self' data: blob:; "
            + "style-src 'self' 'unsafe-inline'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'; connect-src 'self'";

    private final ObjectMapper json;

    public SecurityConfig(ObjectMapper json) {
        this.json = json;
    }

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, CartService cartService, RateLimiter limits, SessionRegistry sessions, ObjectProvider<ClientRegistrationRepository> google,
                                    ObjectProvider<OAuth2UserService<OidcUserRequest, OidcUser>> googleUsers) throws Exception {
        // The frontend reads the XSRF-TOKEN cookie and sends it back in the X-XSRF-TOKEN header.
        CsrfTokenRequestAttributeHandler csrfHandler = new CsrfTokenRequestAttributeHandler();
        csrfHandler.setCsrfRequestAttributeName(null);

        RequestGuard guard = new RequestGuard(limits, this::send);

        http.addFilterBefore(guard, CsrfFilter.class).authorizeHttpRequests(requests -> requests
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/account/**", "/api/orders/**").authenticated()
                        // The rest is the public shop. Unknown addresses must reach the page of the frontend.
                        .anyRequest().permitAll())
                .csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
                        .csrfTokenRequestHandler(csrfHandler))
                .requestCache(cache -> cache.disable())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, e) -> send(response, HttpStatus.UNAUTHORIZED, "Please sign in first"))
                        .accessDeniedHandler((request, response, e) -> send(response, HttpStatus.FORBIDDEN, "You have no access to this")))
                .formLogin(login -> login.loginProcessingUrl(RequestGuard.LOGIN_URL).usernameParameter("login")
                        .successHandler((request, response, user) -> {
                            guard.loginSucceeded(request);
                            mergeCart(cartService, request, user);
                            response.setStatus(HttpStatus.NO_CONTENT.value());
                        })
                        .failureHandler((request, response, e) -> {
                            guard.loginFailed(request);
                            send(response, HttpStatus.UNAUTHORIZED, "The login name or password is not correct");
                        }))
                // Not a limit on devices: the registry lets a password change sign out all other devices.
                .sessionManagement(session -> session.maximumSessions(-1).sessionRegistry(sessions).expiredSessionStrategy(event -> {
                    if ("GET".equals(event.getRequest().getMethod())) {
                        event.getResponse().sendRedirect(event.getRequest().getRequestURI());
                    } else {
                        send(event.getResponse(), HttpStatus.UNAUTHORIZED, "Please sign in first");
                    }
                }))
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler((request, response, user) -> response.setStatus(HttpStatus.NO_CONTENT.value())))
                .headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                        .referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .permissionsPolicyHeader(policy -> policy.policy("camera=(), microphone=(), geolocation=(), payment=(), usb=()"))
                        .crossOriginOpenerPolicy(policy -> policy.policy(CrossOriginOpenerPolicy.SAME_ORIGIN)));

        if (google.getIfAvailable() != null) {
            http.oauth2Login(login -> login.loginPage("/login")
                    .userInfoEndpoint(info -> info.oidcUserService(googleUsers.getObject()))
                    .successHandler((request, response, user) -> {
                        mergeCart(cartService, request, user);
                        response.sendRedirect("/");
                    })
                    .failureHandler((request, response, e) -> response.sendRedirect("/login?error=google")));
        }
        return http.build();
    }

    private static void mergeCart(CartService cartService, HttpServletRequest request, Authentication user) {
        cartService.merge(CartSession.takeToken(request.getSession()), ((ShopUser) user.getPrincipal()).getId());
    }

    private void send(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        json.writeValue(response.getWriter(), new ErrorView(message, Map.of()));
    }

    @Bean
    static SessionRegistry sessionRegistry() {
        return new SessionRegistryImpl();
    }

    /** Tells the registry about sessions that ended. */
    @Bean
    static HttpSessionEventPublisher sessionEvents() {
        return new HttpSessionEventPublisher();
    }

    @Bean
    static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    static UserDetailsService userDetailsService(UserService users) {
        return login -> users.findByLogin(login).map(ShopUser::new)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown login"));
    }
}
