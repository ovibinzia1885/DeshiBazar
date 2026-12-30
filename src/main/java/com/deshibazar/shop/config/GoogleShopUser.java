package com.deshibazar.shop.config;

import com.deshibazar.shop.entity.User;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.util.Map;

/** A shop user who signed in with Google. */
public class GoogleShopUser extends ShopUser implements OidcUser {

    private final OidcUser google;

    public GoogleShopUser(User user, OidcUser google) {
        super(user);
        this.google = google;
    }

    @Override
    public Map<String, Object> getClaims() { return google.getClaims(); }

    @Override
    public OidcUserInfo getUserInfo() { return google.getUserInfo(); }

    @Override
    public OidcIdToken getIdToken() { return google.getIdToken(); }

    @Override
    public Map<String, Object> getAttributes() { return google.getAttributes(); }

    @Override
    public String getName() { return getUsername(); }
}
