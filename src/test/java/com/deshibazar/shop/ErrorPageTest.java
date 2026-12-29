package com.deshibazar.shop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Error pages only appear with a real server. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.datasource.url=jdbc:h2:mem:errors;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class ErrorPageTest {

    @TestConfiguration
    @RestController
    static class Broken {
        @GetMapping("/test-broken")
        String broken() {
            throw new IllegalStateException("secret detail");
        }
    }

    @Autowired TestRestTemplate http;

    private void check(HttpMethod method, String path, int status, String text) {
        HttpHeaders headers = new HttpHeaders();
        headers.setAccept(List.of(MediaType.TEXT_HTML));
        ResponseEntity<String> response = http.exchange(path, method, new HttpEntity<>(headers), String.class);
        assertThat(response.getStatusCode().value()).isEqualTo(status);
        assertThat(response.getBody()).contains(text, "DeshiBazar").doesNotContain("secret detail", "Exception");
    }

    @Test
    void friendlyPagesAreShown() {
        check(HttpMethod.GET, "/no-such-page", 404, "We could not find this page");
        check(HttpMethod.GET, "/product/999999", 404, "We could not find this page");
        check(HttpMethod.GET, "/product/abc", 400, "We could not understand this request");
        check(HttpMethod.POST, "/cart/add", 403, "You cannot open this page");
        check(HttpMethod.GET, "/test-broken", 500, "Something went wrong on our side");
    }
}
