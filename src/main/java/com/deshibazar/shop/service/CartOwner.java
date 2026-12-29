package com.deshibazar.shop.service;

/** Whose cart it is: a signed-in user, or a guest known by a token. Both are null for a guest without a cart. */
public record CartOwner(Long userId, String guestToken) {
}
