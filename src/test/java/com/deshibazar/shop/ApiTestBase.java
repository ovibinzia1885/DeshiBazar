package com.deshibazar.shop;

import org.junit.jupiter.api.BeforeEach;
import com.deshibazar.shop.service.RateLimiter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.util.HashMap;
import java.util.Map;

@IntegrationTest
abstract class ApiTestBase {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EntityManager entities;

    @Autowired RateLimiter limits;

    @BeforeEach
    void forgetEarlierTests() {
        limits.resetAll();
    }

    ApiClient guest() {
        return new ApiClient(mvc, json, entities);
    }

    ApiClient customer() {
        return guest().signIn(ApiClient.CUSTOMER, ApiClient.CUSTOMER_PASSWORD);
    }

    ApiClient admin() {
        return guest().signIn(ApiClient.ADMIN, ApiClient.ADMIN_PASSWORD);
    }

    /** A map that may have null values. */
    static Map<String, Object> map(Object... keysAndValues) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < keysAndValues.length; i += 2) {
            map.put((String) keysAndValues[i], keysAndValues[i + 1]);
        }
        return map;
    }

    static JsonNode find(JsonNode list, String field, String value) {
        for (JsonNode node : list) {
            if (node.get(field).asText().equals(value)) {
                return node;
            }
        }
        throw new AssertionError("No " + field + " " + value + " in " + list);
    }

    JsonNode firstProduct(String category) {
        return guest().get("/products/" + guest().get("/products?category=" + category).at("/items/0/id").asLong());
    }

    static long firstVariant(JsonNode product) {
        return product.at("/variants/0/id").asLong();
    }

    /** Orders one piece of the product and gives the order. */
    static JsonNode order(ApiClient client, JsonNode product, String method, String transactionId, int status) {
        JsonNode length = product.at("/lengths/0");
        JsonNode cart = client.post("/cart", map("variantId", firstVariant(product), "quantity", 1,
                "length", length.isMissingNode() ? null : length.decimalValue()), 200);
        double total = cart.get("subtotal").asDouble() + 70;
        return client.post("/orders", checkout(client, method, transactionId, total), status);
    }

    static Map<String, Object> checkout(ApiClient client, String method, String transactionId, double total) {
        return map("addressId", client.get("/account/addresses").at("/0/id").asLong(), "paymentMethod", method,
                "transactionId", transactionId, "expectedTotal", total);
    }
}
