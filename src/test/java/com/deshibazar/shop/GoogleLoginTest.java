package com.deshibazar.shop;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@IntegrationTest
@TestPropertySource(properties = {"app.google.client-id=test-id", "app.google.client-secret=test-secret",
        "spring.datasource.url=jdbc:h2:mem:google;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1"})
class GoogleLoginTest {

    @Autowired MockMvc mvc;

    @Test
    void sendsTheBrowserToGoogleWhenItIsSetUp() throws Exception {
        mvc.perform(get("/api/session")).andExpect(jsonPath("$.googleLogin").value(true));
        mvc.perform(get("/oauth2/authorization/google")).andExpect(status().isFound()).andExpect(header().string("Location",
                allOf(startsWith("https://accounts.google.com/"), containsString("client_id=test-id"), containsString("/login/oauth2/code/google"))));
        mvc.perform(get("/login/oauth2/code/google?code=x&state=forged")).andExpect(redirectedUrl("/login?error=google"));
    }
}
