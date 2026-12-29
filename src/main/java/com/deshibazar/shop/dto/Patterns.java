package com.deshibazar.shop.dto;

/** Validation rules used by more than one form. */
public final class Patterns {

    public static final String PHONE = "^\\s*(\\+?88)?01[3-9]\\d{8}\\s*$";
    public static final String PHONE_MESSAGE = "Enter a valid Bangladeshi mobile number, for example 01712345678";

    private Patterns() {
    }
}
