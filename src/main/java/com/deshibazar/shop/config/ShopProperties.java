package com.deshibazar.shop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** cardTestMode: card payments are only simulated until a payment provider is connected. */
@ConfigurationProperties("app")
public record ShopProperties(String uploadDir, boolean cardTestMode, Seed seed, Ai ai, Google google) {

    public record Seed(boolean enabled) {
    }

    public record Ai(boolean enabled, String model) {
    }

    public record Google(String clientId, String clientSecret) {
        public boolean configured() {
            return clientId != null && !clientId.isBlank() && clientSecret != null && !clientSecret.isBlank();
        }
    }
}
