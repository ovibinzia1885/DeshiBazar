package com.deshibazar.shop.entity;

/** How an order is paid. Online payment can be added here later without changing old orders. */
public enum PaymentMethod {
    CASH_ON_DELIVERY("Cash on Delivery");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
