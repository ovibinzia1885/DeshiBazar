package com.deshibazar.shop.entity;

import java.util.List;

public enum OrderStatus {
    PENDING("Pending", "warning"),
    CONFIRMED("Confirmed", "info"),
    SHIPPED("Shipped", "primary"),
    DELIVERED("Delivered", "success"),
    CANCELLED("Cancelled", "danger");

    private final String label;
    private final String colour;

    OrderStatus(String label, String colour) {
        this.label = label;
        this.colour = colour;
    }

    public String getLabel() {
        return label;
    }

    /** Bootstrap colour name of the status badge. */
    public String getColour() {
        return colour;
    }

    /** Delivered and cancelled orders are final. */
    public List<OrderStatus> nextStatuses() {
        return switch (this) {
            case PENDING -> List.of(CONFIRMED, CANCELLED);
            case CONFIRMED -> List.of(SHIPPED, CANCELLED);
            case SHIPPED -> List.of(DELIVERED, CANCELLED);
            case DELIVERED, CANCELLED -> List.of();
        };
    }
}
