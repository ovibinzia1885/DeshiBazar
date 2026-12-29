package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.PasswordForm;
import com.deshibazar.shop.dto.RegistrationForm;
import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.entity.User;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock UserRepository users;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(users, encoder);
    }

    private static RegistrationForm form() {
        RegistrationForm form = new RegistrationForm();
        form.setName("Karim");
        form.setEmail(" Karim@Example.COM ");
        form.setPhone("8801712345678");
        form.setPassword("secret-123");
        form.setConfirmPassword("secret-123");
        return form;
    }

    @Test
    void storesAHashedPasswordAndNormalisedContactDetails() {
        when(users.saveAndFlush(any())).thenAnswer(i -> i.getArgument(0));
        service.register(form());
        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).saveAndFlush(saved.capture());
        User user = saved.getValue();
        assertThat(user.getEmail()).isEqualTo("karim@example.com");
        assertThat(user.getPhone()).isEqualTo("01712345678");
        assertThat(user.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(user.getPasswordHash()).startsWith("$2a$").isNotEqualTo("secret-123");
        assertThat(encoder.matches("secret-123", user.getPasswordHash())).isTrue();
    }

    @Test
    void refusesADuplicateEmail() {
        when(users.existsByEmail("karim@example.com")).thenReturn(true);
        assertThatThrownBy(() -> service.register(form())).isInstanceOf(ShopException.class)
                .extracting("field").isEqualTo("email");
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void refusesPasswordsThatDiffer() {
        RegistrationForm form = form();
        form.setConfirmPassword("other");
        assertThatThrownBy(() -> service.register(form)).isInstanceOf(ShopException.class)
                .extracting("field").isEqualTo("confirmPassword");
    }

    @Test
    void changesThePasswordOnlyWithTheCurrentOne() {
        User user = new User("A", "a@b.c", "01700000000", encoder.encode("old-password"), Role.CUSTOMER);
        when(users.findById(1L)).thenReturn(Optional.of(user));
        PasswordForm form = new PasswordForm();
        form.setCurrentPassword("wrong");
        form.setNewPassword("new-password");
        form.setConfirmPassword("new-password");
        assertThatThrownBy(() -> service.changePassword(1L, form)).extracting("field").isEqualTo("currentPassword");
        form.setCurrentPassword("old-password");
        service.changePassword(1L, form);
        assertThat(encoder.matches("new-password", user.getPasswordHash())).isTrue();
    }
}
