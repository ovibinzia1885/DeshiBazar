package com.deshibazar.shop.dto;

import com.deshibazar.shop.entity.Order;
import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

public record OrderView(Long id, String orderNumber, OrderStatus status, PaymentMethod paymentMethod, String customerName, String customerEmail,
                        String recipientName, String phone, String address, String city, String note,
                        BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal total, LocalDateTime createdAt,
                        List<Item> items) {

    public static final ZoneId SHOP_ZONE = ZoneId.of("Asia/Dhaka");

    public record Item(Long productId, String name, String image, String options, int quantity,
                       BigDecimal unitPrice, BigDecimal lineTotal) {
    }

    public static OrderView of(Order o) {
        return new OrderView(o.getId(), o.getOrderNumber(), o.getStatus(), o.getPaymentMethod(), o.getUser().getName(), o.getUser().getEmail(),
                o.getRecipientName(), o.getPhone(), o.getAddress(), o.getCity(), o.getNote(),
                o.getSubtotal(), o.getDeliveryFee(), o.getTotal(), LocalDateTime.ofInstant(o.getCreatedAt(), SHOP_ZONE),
                o.getItems().stream().map(i -> new Item(i.getProductId(), i.getProductName(), i.getImageUrl(),
                        i.getOptions(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal())).toList());
    }

    public int itemCount() {
        return items.stream().mapToInt(Item::quantity).sum();
    }
}
