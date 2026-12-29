package com.deshibazar.shop.dto;

import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.ProductType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

public record ProductView(Long id, String name, String description, BigDecimal price, BigDecimal discountPrice,
                          BigDecimal effectivePrice, BigDecimal stock, String fabricType, boolean featured,
                          ProductType type, String categoryName, String categorySlug, List<String> images,
                          List<String> colours, List<String> sizes, List<BigDecimal> lengths) {

    public static final String NO_IMAGE = "/images/no-image.svg";

    public static ProductView of(Product p) {
        return new ProductView(p.getId(), p.getName(), p.getDescription(), p.getPrice(), p.getDiscountPrice(),
                p.effectivePrice(), p.getStock(), p.getFabricType(), p.isFeatured(), p.getCategory().getType(),
                p.getCategory().getName(), p.getCategory().getSlug(), List.copyOf(p.getImages()),
                List.copyOf(p.getColours()), List.copyOf(p.getSizes()),
                p.getLengths().stream().map(ProductView::plain).toList());
    }

    /** 3.00 becomes 3 and 2.50 becomes 2.5. */
    public static BigDecimal plain(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        return stripped.scale() < 0 ? stripped.setScale(0) : stripped;
    }

    public String mainImage() {
        return images.isEmpty() ? NO_IMAGE : images.getFirst();
    }

    public boolean soldByYard() {
        return type.soldByYard();
    }

    /** The smallest amount that can be bought must still be there. */
    public boolean inStock() {
        BigDecimal smallest = lengths.stream().min(BigDecimal::compareTo).orElse(BigDecimal.ONE);
        return stock.compareTo(smallest) >= 0;
    }

    public String stockText() {
        return plain(stock).toPlainString() + (soldByYard() ? " gaj" : " pcs");
    }

    public int discountPercent() {
        return discountPrice == null ? 0 : price.subtract(discountPrice).multiply(BigDecimal.valueOf(100))
                .divide(price, 0, RoundingMode.HALF_UP).intValue();
    }
}
