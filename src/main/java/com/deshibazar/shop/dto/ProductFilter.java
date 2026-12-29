package com.deshibazar.shop.dto;

import java.math.BigDecimal;

/** Search, price range and sort order from the product list page. All parts are optional. */
public record ProductFilter(String q, BigDecimal min, BigDecimal max, String sort) {
}
