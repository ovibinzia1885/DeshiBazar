package com.deshibazar.shop.service;

import org.springframework.data.domain.PageRequest;

/** Page requests from page numbers the browser sends. */
final class Pages {

    private Pages() {
    }

    /**
     * Page {@code page} of {@code size} rows. A negative page is the first page. A page so far out that its first row
     * would be past the largest database offset is the last such page, which is simply empty, instead of an error.
     */
    static PageRequest of(int page, int size) {
        return PageRequest.of(Math.clamp(page, 0, Integer.MAX_VALUE / size), size);
    }
}
