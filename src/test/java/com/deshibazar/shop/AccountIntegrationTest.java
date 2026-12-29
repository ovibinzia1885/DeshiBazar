package com.deshibazar.shop;

import com.deshibazar.shop.dto.RegistrationForm;
import com.deshibazar.shop.repository.UserRepository;
import com.deshibazar.shop.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@IntegrationTest
class AccountIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired UserService userService;

    private static MockHttpServletRequestBuilder registration(String email, String phone, String password) {
        return post("/register").with(csrf()).param("name", "Karim").param("email", email).param("phone", phone)
                .param("password", password).param("confirmPassword", password);
    }

    @Test
    void registersAndLogsIn() throws Exception {
        mvc.perform(registration("Karim@Example.com", "01712345678", "secret-123")).andExpect(redirectedUrl("/login"));
        assertThat(users.findByEmail("karim@example.com")).isPresent();
        mvc.perform(formLogin().userParameter("email").user("KARIM@example.com").password("secret-123"))
                .andExpect(redirectedUrl("/")).andExpect(authenticated().withRoles("CUSTOMER"));
    }

    @Test
    void showsValidationMessages() throws Exception {
        mvc.perform(registration("not-an-email", "12345", "short")).andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registrationForm", "email", "phone", "password"))
                .andExpect(content().string(containsString("Enter a valid email address")));
    }

    @Test
    void refusesADuplicateEmailInAnyCase() throws Exception {
        long before = users.count();
        mvc.perform(registration("CUSTOMER@deshibazar.local", "01712345678", "secret-123")).andExpect(status().isOk())
                .andExpect(content().string(containsString("An account with this email already exists")));
        assertThat(users.count()).isEqualTo(before);
    }

    @Test
    void refusesAWrongPasswordAndAMissingCsrfToken() throws Exception {
        mvc.perform(formLogin().userParameter("email").user("customer@deshibazar.local").password("wrong"))
                .andExpect(redirectedUrl("/login?error")).andExpect(unauthenticated());
        mvc.perform(post("/register").param("name", "x")).andExpect(status().isForbidden());
    }

    @Test
    void logsOut() throws Exception {
        mvc.perform(post("/logout").with(csrf()).with(user("x"))).andExpect(redirectedUrl("/?logout"))
                .andExpect(unauthenticated());
    }

    @Test
    void privatePagesNeedALogin() throws Exception {
        for (String path : new String[]{"/checkout", "/orders", "/profile", "/admin", "/admin/products"}) {
            mvc.perform(get(path)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        }
    }

    @Test
    void profileIsSaved() throws Exception {
        RegistrationForm form = new RegistrationForm();
        form.setName("Old");
        form.setEmail("p@example.com");
        form.setPhone("01712345678");
        form.setPassword("secret-123");
        form.setConfirmPassword("secret-123");
        Long id = userService.register(form);
        var principal = user(new com.deshibazar.shop.config.ShopUser(users.findById(id).orElseThrow()));

        mvc.perform(post("/profile").with(csrf()).with(principal).param("name", "New Name").param("phone", "01812345678")
                .param("address", "Road 2")).andExpect(redirectedUrl("/profile"));
        assertThat(userService.get(id).name()).isEqualTo("New Name");
        mvc.perform(get("/profile").with(principal)).andExpect(content().string(containsString("Road 2")));

        mvc.perform(post("/profile/password").with(csrf()).with(principal).param("currentPassword", "wrong")
                        .param("newPassword", "changed-123").param("confirmPassword", "changed-123"))
                .andExpect(status().isOk()).andExpect(content().string(containsString("The current password is not correct")));
    }
}
