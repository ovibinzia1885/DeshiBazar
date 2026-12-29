package com.deshibazar.shop.exception;

/** A rule of the shop was broken. The message is shown to the user; field is null for a general message. */
public class ShopException extends RuntimeException {

    private final String field;

    public ShopException(String message) {
        this(null, message);
    }

    public ShopException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
