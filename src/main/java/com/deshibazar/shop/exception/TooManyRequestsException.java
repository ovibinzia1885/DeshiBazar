package com.deshibazar.shop.exception;

/** Somebody does the same thing too often. */
public class TooManyRequestsException extends RuntimeException {

    public static final String MESSAGE = "You tried this too often. Please wait a while and try again.";

    public TooManyRequestsException() {
        super(MESSAGE);
    }
}
