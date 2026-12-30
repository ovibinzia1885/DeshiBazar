package com.deshibazar.shop.config;

import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.service.UserService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

/** Google sign-in. Only active when GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET are set. */
@Configuration
@ConditionalOnExpression("!'${app.google.client-id:}'.isBlank() and !'${app.google.client-secret:}'.isBlank()")
public class GoogleLoginConfig {

    @Bean
    ClientRegistrationRepository clientRegistrationRepository(ShopProperties properties) {
        return new InMemoryClientRegistrationRepository(CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(properties.google().clientId()).clientSecret(properties.google().clientSecret()).build());
    }

    @Bean
    OAuth2UserService<OidcUserRequest, OidcUser> googleUserService(UserService userService) {
        OidcUserService google = new OidcUserService();
        return request -> {
            OidcUser user = google.loadUser(request);
            if (user.getEmail() == null || !Boolean.TRUE.equals(user.getEmailVerified())) {
                throw refused("Google has not verified this email address");
            }
            try {
                return new GoogleShopUser(userService.googleUser(user.getSubject(), user.getEmail(), user.getFullName()), user);
            } catch (ShopException e) {
                throw refused(e.getMessage());
            }
        };
    }

    private static OAuth2AuthenticationException refused(String message) {
        return new OAuth2AuthenticationException(new OAuth2Error("access_denied"), message);
    }
}
