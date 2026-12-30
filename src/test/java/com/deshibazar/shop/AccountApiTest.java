package com.deshibazar.shop;

import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.entity.User;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.UserRepository;
import com.deshibazar.shop.service.UserService;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AccountApiTest extends ApiTestBase {

    @Autowired UserRepository users;
    @Autowired UserService userService;

    private static Map<String, Object> registration() {
        return map("name", "Karim", "username", "Karim.99", "email", "Karim@Example.com", "phone", "+8801811111111",
                "password", "Secret-123", "confirmPassword", "Secret-123");
    }

    @Test
    void signsInWithUsernameEmailOrPhone() {
        guest().post("/auth/register", registration(), 201);
        for (String login : new String[]{"karim.99", "KARIM.99", " karim@example.COM ", "01811111111", "+8801811111111"}) {
            assertThat(guest().signIn(login, "Secret-123").get("/session").at("/user/name").asText()).isEqualTo("Karim");
        }
        User saved = users.findByUsername("karim.99").orElseThrow();
        assertThat(saved.getPasswordHash()).startsWith("$2a$");
        assertThat(saved.getRole()).isEqualTo(Role.CUSTOMER);
    }

    @Test
    void refusesWrongPasswords() throws Exception {
        for (String login : new String[]{"rahim", "nobody", ""}) {
            mvc.perform(post("/api/auth/login").param("login", login).param("password", "wrong").with(csrf())).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void theEmailIsOptionalAndEasyPasswordsAreRefused() {
        Map<String, Object> data = registration();
        data.put("email", "");
        for (String easy : new String[]{"password123", "Karim.99", "11111111"}) {
            data.put("password", easy);
            data.put("confirmPassword", easy);
            assertThat(guest().post("/auth/register", data, 400).get("fields").has("password")).as(easy).isTrue();
        }
        data.put("password", "Secret-123");
        data.put("confirmPassword", "Secret-123");
        guest().post("/auth/register", data, 201);
        assertThat(guest().signIn("karim.99", "Secret-123").get("/session").at("/user/email").isNull()).isTrue();
        guest().signIn("karim.99", "Secret-123").get("/admin/dashboard", 403);
    }

    @Test
    void passwordGuessingIsStopped() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/auth/login").param("login", "rahim").param("password", "wrong" + i).with(csrf())).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").param("login", " RAHIM").param("password", ApiClient.CUSTOMER_PASSWORD).with(csrf()))
                .andExpect(status().isTooManyRequests());
        for (int i = 0; i < 25; i++) {
            mvc.perform(post("/api/auth/login").param("login", "user" + i).param("password", "x").with(csrf())).andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/auth/login").param("login", "admin").param("password", ApiClient.ADMIN_PASSWORD).with(csrf()))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void largeRequestsAreRefused() throws Exception {
        mvc.perform(post("/api/advisor").contentType(MediaType.APPLICATION_JSON).content("x".repeat(100_001)).with(csrf()))
                .andExpect(status().isPayloadTooLarge());
        mvc.perform(post("/api/admin/products").content("x".repeat(100_001))).andExpect(status().isPayloadTooLarge());
    }

    @Test
    void aNewPasswordSignsOutOtherDevices() {
        ApiClient phone = customer();
        ApiClient laptop = customer();
        laptop.put("/account/password", map("currentPassword", ApiClient.CUSTOMER_PASSWORD, "newPassword", "Another-1", "confirmPassword", "Another-1"), 200);
        phone.get("/orders", 302);
        phone.get("/orders", 401);
        laptop.get("/orders");
    }

    @Test
    void registrationNamesTheWrongFields() {
        Map<String, Object> bad = map("name", " ", "username", "01712345678", "email", "x", "phone", "123", "password", "short", "confirmPassword", "x");
        assertThat(guest().post("/auth/register", bad, 400).get("fields").properties()).extracting(Map.Entry::getKey)
                .containsExactlyInAnyOrder("name", "username", "email", "phone", "password");
        guest().post("/auth/register", registration(), 201);
        Map<String, Object> second = registration();
        assertThat(guest().post("/auth/register", second, 400).get("fields").has("username")).isTrue();
        second.put("username", "other");
        assertThat(guest().post("/auth/register", second, 400).get("fields").has("email")).isTrue();
        second.put("email", "other@example.com");
        assertThat(guest().post("/auth/register", second, 400).get("fields").has("phone")).isTrue();
        second.put("phone", "01822222222");
        second.put("confirmPassword", "different");
        assertThat(guest().post("/auth/register", second, 400).get("fields").has("confirmPassword")).isTrue();
    }

    @Test
    void changesNeedTheCsrfToken() throws Exception {
        mvc.perform(post("/api/advisor").contentType(MediaType.APPLICATION_JSON).content("{\"query\":\"silk\"}")).andExpect(status().isForbidden());
    }

    @Test
    void signingOutEndsTheSession() {
        ApiClient customer = customer();
        customer.post("/auth/logout", Map.of(), 204);
        assertThat(customer.get("/session").get("user").isNull()).isTrue();
        customer.get("/orders", 401);
    }

    @Test
    void profileAndPassword() {
        ApiClient customer = customer();
        assertThat(customer.put("/account/profile", map("name", "Rahim", "phone", "01700000001"), 400).get("fields").has("phone")).isTrue();
        customer.put("/account/profile", map("name", "Rahim U", "phone", "01700000099"), 200);
        assertThat(customer.get("/session").at("/user/phone").asText()).isEqualTo("01700000099");
        customer.put("/account/password", map("currentPassword", "wrong", "newPassword", "Another-1", "confirmPassword", "Another-1"), 400);
        customer.put("/account/password", map("currentPassword", ApiClient.CUSTOMER_PASSWORD, "newPassword", "Another-1", "confirmPassword", "Another-1"), 200);
        guest().signIn("rahim", "Another-1");
    }

    @Test
    void theAddressBookHasOneDefaultAndIsPrivate() {
        ApiClient customer = customer();
        Map<String, Object> office = map("label", "Office", "recipientName", "Rahim", "phone", "01700000002", "district", "Sylhet",
                "area", "Zindabazar", "details", "Floor 3", "defaultAddress", true);
        long id = customer.post("/account/addresses", office, 200).get("id").asLong();
        JsonNode list = customer.get("/account/addresses");
        assertThat(list).hasSize(2);
        assertThat(list.at("/0/label").asText()).isEqualTo("Office");
        assertThat(list.at("/1/defaultAddress").asBoolean()).isFalse();
        admin().put("/account/addresses/" + id, office, 404);
        admin().delete("/account/addresses/" + id, 404);
        customer.delete("/account/addresses/" + id, 200);
        assertThat(customer.get("/account/addresses").at("/0/defaultAddress").asBoolean()).isTrue();
        office.put("district", "Atlantis");
        customer.post("/account/addresses", office, 400);
    }

    @Test
    void googleUsersGetAnAccountOrAreLinkedSafely() {
        User created = userService.googleUser("g-1", "New.Person@gmail.com", "New Person");
        assertThat(created.getUsername()).isEqualTo("new.person");
        assertThat(created.getPhone()).isNull();
        assertThat(userService.googleUser("g-1", "changed@gmail.com", "X").getId()).isEqualTo(created.getId());

        // Whoever registered this email without proof must not keep a way in.
        User linked = userService.googleUser("g-2", "customer@deshibazar.local", "Rahim");
        assertThat(linked.getUsername()).isEqualTo("rahim");
        assertThat(linked.getPasswordHash()).isNull();
        assertThatThrownBy(() -> userService.googleUser("g-3", "admin@deshibazar.local", "Admin")).isInstanceOf(ShopException.class);
        assertThatThrownBy(() -> userService.googleUser("g-4", "customer@deshibazar.local", "Other")).isInstanceOf(ShopException.class);
    }
}
