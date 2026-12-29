package com.deshibazar.shop.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

@ConfigurationProperties("app")
public record ShopProperties(String uploadDir, BigDecimal deliveryFee, BigDecimal freeDeliveryFrom, Seed seed) {

    public record Seed(boolean enabled) {
    }
}
