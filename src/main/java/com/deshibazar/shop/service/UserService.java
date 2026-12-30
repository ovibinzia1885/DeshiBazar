package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Requests.PasswordChange;
import com.deshibazar.shop.dto.Requests.Profile;
import com.deshibazar.shop.dto.Requests.Registration;
import com.deshibazar.shop.dto.Views.CustomerView;
import com.deshibazar.shop.dto.Views.PageView;
import com.deshibazar.shop.dto.Views.UserView;
import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.entity.User;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.UserRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Long register(Registration data) {
        checkNewPassword("password", data.password(), data.confirmPassword());
        String email = normaliseEmail(data.email());
        String username = data.username().strip().toLowerCase(Locale.ROOT);
        String phone = normalisePhone(data.phone());
        if (users.existsByUsername(username)) {
            throw new ShopException("username", "This username is taken");
        }
        if (users.existsByEmail(email)) {
            throw new ShopException("email", "An account with this email already exists");
        }
        checkPhoneIsFree(phone);
        return users.saveAndFlush(new User(data.name().strip(), username, email, phone,
                passwordEncoder.encode(data.password()), Role.CUSTOMER)).getId();
    }

    /** Finds a user by email, phone number or username. */
    public Optional<User> findByLogin(String login) {
        String text = login == null ? "" : login.strip();
        if (text.contains("@")) {
            return users.findByEmail(normaliseEmail(text));
        }
        if (text.matches("(\\+?88)?01[3-9]\\d{8}")) {
            return users.findByPhone(normalisePhone(text));
        }
        return users.findByUsername(text.toLowerCase(Locale.ROOT));
    }

    /**
     * The account for somebody whom Google has identified. An account with the same email is linked. Its password is
     * removed, because the shop never checked who registered that email address. An admin account is never linked.
     */
    @Transactional
    public User googleUser(String googleId, String verifiedEmail, String name) {
        Optional<User> known = users.findByGoogleId(googleId);
        if (known.isPresent()) {
            return known.get();
        }
        String email = normaliseEmail(verifiedEmail);
        User user = users.findByEmail(email).orElse(null);
        if (user == null) {
            String displayName = name == null || name.isBlank() ? email : name.strip();
            user = users.save(new User(displayName.substring(0, Math.min(100, displayName.length())), freeUsername(email),
                    email, null, null, Role.CUSTOMER));
        } else if (user.getRole() == Role.ADMIN || user.getGoogleId() != null) {
            throw new ShopException("This account cannot be used with Google");
        } else {
            user.setPasswordHash(null);
        }
        user.setGoogleId(googleId);
        return user;
    }

    private String freeUsername(String email) {
        String base = email.substring(0, email.indexOf('@')).replaceAll("[^a-z0-9._]", "").replaceAll("^[^a-z]+", "");
        base = base.length() < 3 ? "user" : base.substring(0, Math.min(25, base.length()));
        String username = base;
        for (int i = 2; users.existsByUsername(username); i++) {
            username = base + i;
        }
        return username;
    }

    public Optional<UserView> find(Long id) {
        return users.findById(id).map(UserView::of);
    }

    @Transactional
    public void updateProfile(Long id, Profile data) {
        User user = get(id);
        String phone = normalisePhone(data.phone());
        if (!phone.equals(user.getPhone())) {
            checkPhoneIsFree(phone);
        }
        user.setName(data.name().strip());
        user.setPhone(phone);
    }

    @Transactional
    public void changePassword(Long id, PasswordChange data) {
        User user = get(id);
        if (user.getPasswordHash() != null && (data.currentPassword() == null
                || !passwordEncoder.matches(data.currentPassword(), user.getPasswordHash()))) {
            throw new ShopException("currentPassword", "The current password is not correct");
        }
        checkNewPassword("newPassword", data.newPassword(), data.confirmPassword());
        user.setPasswordHash(passwordEncoder.encode(data.newPassword()));
    }

    public PageView<CustomerView> customers(int page) {
        return PageView.of(users.findByRoleOrderByIdDesc(Role.CUSTOMER, PageRequest.of(Math.max(page, 0), 20)).map(CustomerView::of));
    }

    static String normaliseEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** +8801712345678 and 8801712345678 are stored as 01712345678. */
    static String normalisePhone(String phone) {
        String digits = phone.strip();
        return digits.substring(digits.length() - 11);
    }

    private void checkPhoneIsFree(String phone) {
        if (users.existsByPhone(phone)) {
            throw new ShopException("phone", "An account with this phone number already exists");
        }
    }

    private static void checkNewPassword(String field, String password, String repeated) {
        // BCrypt only reads the first 72 bytes.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ShopException(field, "This password is too long");
        }
        if (!password.equals(repeated)) {
            throw new ShopException("confirmPassword", "The two passwords are not the same");
        }
    }

    private User get(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("No user " + id));
    }
}
