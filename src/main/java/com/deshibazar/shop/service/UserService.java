package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.CustomerView;
import com.deshibazar.shop.dto.PasswordForm;
import com.deshibazar.shop.dto.ProfileForm;
import com.deshibazar.shop.dto.RegistrationForm;
import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.entity.User;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final String DUPLICATE_EMAIL = "An account with this email already exists";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository users, PasswordEncoder passwordEncoder) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Long register(RegistrationForm form) {
        checkNewPassword("password", form.getPassword(), form.getConfirmPassword());
        String email = normaliseEmail(form.getEmail());
        if (users.existsByEmail(email)) {
            throw new ShopException("email", DUPLICATE_EMAIL);
        }
        try {
            return users.saveAndFlush(new User(form.getName().strip(), email, normalisePhone(form.getPhone()),
                    passwordEncoder.encode(form.getPassword()), Role.CUSTOMER)).getId();
        } catch (DataIntegrityViolationException e) {
            // Somebody registered the same address at the same moment.
            throw new ShopException("email", DUPLICATE_EMAIL);
        }
    }

    public CustomerView get(Long id) {
        return CustomerView.of(find(id));
    }

    @Transactional
    public void updateProfile(Long id, ProfileForm form) {
        User user = find(id);
        user.setName(form.getName().strip());
        user.setPhone(normalisePhone(form.getPhone()));
        user.setAddress(form.getAddress() == null || form.getAddress().isBlank() ? null : form.getAddress().strip());
    }

    @Transactional
    public void changePassword(Long id, PasswordForm form) {
        User user = find(id);
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new ShopException("currentPassword", "The current password is not correct");
        }
        checkNewPassword("newPassword", form.getNewPassword(), form.getConfirmPassword());
        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
    }

    public Page<CustomerView> customers(int page) {
        return users.findByRoleOrderByIdDesc(Role.CUSTOMER, PageRequest.of(Math.max(page, 0), 20)).map(CustomerView::of);
    }

    public static String normaliseEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    /** +8801712345678 and 8801712345678 are stored as 01712345678. */
    static String normalisePhone(String phone) {
        String digits = phone.strip();
        return digits.substring(digits.length() - 11);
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

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("No user " + id));
    }
}
