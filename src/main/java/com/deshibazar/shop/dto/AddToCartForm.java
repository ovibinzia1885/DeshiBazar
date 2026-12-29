package com.deshibazar.shop.dto;

import java.math.BigDecimal;

public record AddToCartForm(Long productId, String colour, String size, BigDecimal length, Integer quantity) {
}
