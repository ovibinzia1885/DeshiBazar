package com.deshibazar.shop.dto;

import com.deshibazar.shop.entity.User;

import java.time.LocalDateTime;

public record CustomerView(Long id, String name, String email, String phone, String address, LocalDateTime createdAt) {

    public static CustomerView of(User u) {
        return new CustomerView(u.getId(), u.getName(), u.getEmail(), u.getPhone(), u.getAddress(),
                LocalDateTime.ofInstant(u.getCreatedAt(), OrderView.SHOP_ZONE));
    }
}
