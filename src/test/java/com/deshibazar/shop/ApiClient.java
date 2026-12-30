package com.deshibazar.shop;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** One browser: keeps its session and checks the status of every answer. */
class ApiClient {

    static final String CUSTOMER = "rahim";
    static final String CUSTOMER_PASSWORD = "Customer@12345";
    static final String ADMIN = "admin";
    static final String ADMIN_PASSWORD = "Admin@12345";

    private final MockMvc mvc;
    private final ObjectMapper json;
    private final EntityManager entities;
    private MockHttpSession session = new MockHttpSession();

    ApiClient(MockMvc mvc, ObjectMapper json, EntityManager entities) {
        this.mvc = mvc;
        this.json = json;
        this.entities = entities;
    }

    ApiClient signIn(String login, String password) {
        send(request(HttpMethod.POST, "/api/auth/login").param("login", login).param("password", password).with(csrf()), 204);
        return this;
    }

    JsonNode get(String path) {
        return get(path, 200);
    }

    JsonNode get(String path, int status) {
        return send(request(HttpMethod.GET, "/api" + path), status);
    }

    JsonNode post(String path, Object body, int status) {
        return send(HttpMethod.POST, path, body, status);
    }

    JsonNode put(String path, Object body, int status) {
        return send(HttpMethod.PUT, path, body, status);
    }

    JsonNode delete(String path, int status) {
        return send(request(HttpMethod.DELETE, "/api" + path).with(csrf()), status);
    }

    JsonNode saveProduct(Long id, Map<String, Object> product, int status, byte[]... images) {
        MockMultipartHttpServletRequestBuilder form = id == null ? multipart("/api/admin/products")
                : multipart(HttpMethod.PUT, "/api/admin/products/" + id);
        form.file(new MockMultipartFile("product", "", MediaType.APPLICATION_JSON_VALUE, write(product)));
        for (byte[] image : images) {
            form.file(new MockMultipartFile("files", "photo.jpg", "image/jpeg", image));
        }
        return send(form.with(csrf()), status);
    }

    JsonNode send(HttpMethod method, String path, Object body, int status) {
        return send(request(method, "/api" + path).contentType(MediaType.APPLICATION_JSON).content(write(body)).with(csrf()), status);
    }

    JsonNode send(MockHttpServletRequestBuilder request, int status) {
        try {
            var result = mvc.perform(request.session(session)).andReturn();
            MockHttpServletResponse response = result.getResponse();
            String body = response.getContentAsString(StandardCharsets.UTF_8);
            assertThat(response.getStatus()).as(body).isEqualTo(status);
            if (session.isInvalid()) {
                session = new MockHttpSession();
            }
            // Every request of a real browser starts without cached entities.
            entities.flush();
            entities.clear();
            return body.isEmpty() || !String.valueOf(response.getContentType()).contains("json") ? null : json.readTree(body);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private byte[] write(Object body) {
        try {
            return json.writeValueAsBytes(body);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
