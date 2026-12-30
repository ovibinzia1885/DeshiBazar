package com.deshibazar.shop.config;

import com.deshibazar.shop.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/** The signed-in user, as kept in the session. */
public class ShopUser implements UserDetails {

    private final Long id;
    private final String username;
    private final String passwordHash;
    private final String role;

    public ShopUser(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole().name();
    }

    public Long getId() { return id; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    /** Empty for a Google user without a password; no password matches that. */
    @Override
    public String getPassword() { return passwordHash == null ? "" : passwordHash; }

    @Override
    public String getUsername() { return username; }
}
