package com.deshibazar.shop.controller;

import com.deshibazar.shop.exception.ShopException;
import org.springframework.validation.BindingResult;

/** Shows a broken shop rule next to the form field it is about. */
public final class FormErrors {

    private FormErrors() {
    }

    public static void add(BindingResult result, ShopException e) {
        if (e.getField() == null) {
            result.reject("shop", e.getMessage());
        } else {
            result.rejectValue(e.getField(), "shop", e.getMessage());
        }
    }
}
