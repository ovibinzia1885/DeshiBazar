package com.deshibazar.shop.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartView(List<Line> lines, BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal total) {

    public record Line(Long id, Long productId, String name, String image, String options, int quantity,
                       BigDecimal unitPrice, BigDecimal lineTotal, boolean available) {
    }

    public boolean empty() {
        return lines.isEmpty();
    }

    public int count() {
        return lines.stream().mapToInt(Line::quantity).sum();
    }

    /** False when a line needs more than what is left in stock. */
    public boolean canCheckout() {
        return !empty() && lines.stream().allMatch(Line::available);
    }
}
