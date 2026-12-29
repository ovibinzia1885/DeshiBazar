package com.deshibazar.shop.service;

import com.deshibazar.shop.entity.Category;
import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.ProductType;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Stream;

final class TestData {

    private TestData() {
    }

    static Product panjabi(long id, String price, String discount, String stock) {
        return product(id, ProductType.PANJABI, price, discount, stock, List.of("S", "M"), List.of());
    }

    static Product fabric(long id, String price, String stock) {
        return product(id, ProductType.FABRIC, price, null, stock, List.of(),
                Stream.of("2.50", "3.00").map(BigDecimal::new).toList());
    }

    private static Product product(long id, ProductType type, String price, String discount, String stock,
                                   List<String> sizes, List<BigDecimal> lengths) {
        Product p = new Product();
        ReflectionTestUtils.setField(p, "id", id);
        p.setCategory(new Category(type.name(), type.name().toLowerCase(), type, "/x.svg"));
        p.setName("Product " + id);
        p.setDescription("Text");
        p.setPrice(new BigDecimal(price));
        p.setDiscountPrice(discount == null ? null : new BigDecimal(discount));
        p.setStock(new BigDecimal(stock));
        p.replaceOptions(List.of("White", "Black"), sizes, lengths);
        return p;
    }
}
