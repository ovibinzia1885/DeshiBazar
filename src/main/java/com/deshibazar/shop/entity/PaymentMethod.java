package com.deshibazar.shop.entity;

/** How an order is paid. */
public enum PaymentMethod {
    CASH_ON_DELIVERY("Cash on Delivery"),
    BKASH("bKash"),
    NAGAD("Nagad"),
    BANK_CARD("Bank card");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() { return label; }

    public boolean isOnline() { return this != CASH_ON_DELIVERY; }

    /** The customer sends money to the shop's number and types in the transaction ID. */
    public boolean isMobile() { return this == BKASH || this == NAGAD; }
}
