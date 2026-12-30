package com.deshibazar.shop.entity;

import java.util.List;

public enum PaymentStatus {
    UNPAID("Unpaid"),
    SUBMITTED("Waiting for check"),
    REJECTED("Payment not found"),
    PAID("Paid"),
    REFUND_DUE("Refund due"),
    REFUNDED("Refunded");

    private final String label;

    PaymentStatus(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    /** What the admin can change it to by hand. */
    public List<PaymentStatus> nextStatuses() {
        return switch (this) {
            case SUBMITTED -> List.of(PAID, REJECTED);
            case REFUND_DUE -> List.of(REFUNDED);
            case UNPAID, REJECTED, PAID, REFUNDED -> List.of();
        };
    }
}
