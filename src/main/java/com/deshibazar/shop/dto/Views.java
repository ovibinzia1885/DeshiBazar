package com.deshibazar.shop.dto;

import com.deshibazar.shop.entity.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** What the browser receives. */
public final class Views {

    private Views() {
    }

    public record PageView<T>(List<T> items, int page, int size, long total, int pages) {
        public static <T> PageView<T> of(org.springframework.data.domain.Page<T> p) {
            return new PageView<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
        }
    }

    public record SessionView(UserView user, long cartCount, boolean googleLogin) {
    }

    public record UserView(Long id, String name, String username, String email, String phone, boolean admin, boolean hasPassword) {
        public static UserView of(User u) {
            return new UserView(u.getId(), u.getName(), u.getUsername(), u.getEmail(), u.getPhone(),
                    u.getRole() == Role.ADMIN, u.getPasswordHash() != null);
        }
    }

    public record CustomerView(Long id, String name, String username, String email, String phone, Instant createdAt) {
        public static CustomerView of(User u) {
            return new CustomerView(u.getId(), u.getName(), u.getUsername(), u.getEmail(), u.getPhone(), u.getCreatedAt());
        }
    }

    public record AddressView(Long id, String label, String recipientName, String phone, String district, String area,
                              String details, boolean defaultAddress) {
        public static AddressView of(Address a) {
            return new AddressView(a.getId(), a.getLabel(), a.getRecipientName(), a.getPhone(), a.getDistrict(), a.getArea(),
                    a.getDetails(), a.isDefaultAddress());
        }
    }

    public record SubcategoryView(Long id, String name, long products) {
    }

    public record CategoryView(Long id, String name, String slug, ProductType type, String image, List<SubcategoryView> subcategories) {
    }

    /** number is set for bKash and Nagad; test is true while card payments are only simulated. */
    public record PaymentOption(PaymentMethod method, String label, boolean online, boolean mobile, boolean available,
                                String number, boolean test) {
    }

    public record CatalogView(List<CategoryView> categories, List<String> districts, BigDecimal deliveryInsideDhaka,
                              BigDecimal deliveryOutsideDhaka, BigDecimal onlineChargePercent, List<PaymentOption> payments,
                              List<Courier> couriers) {
    }

    public record ProductCard(Long id, String name, String image, BigDecimal price, BigDecimal discountPrice,
                              BigDecimal effectivePrice, boolean byYard, boolean inStock, double rating, long reviews,
                              String categoryName, String subcategoryName, BigDecimal stock, String summary) {
    }

    public record VariantView(Long id, String colour, String size, BigDecimal stock) {
    }

    public record ProductDetail(Long id, String name, String description, BigDecimal price, BigDecimal discountPrice,
                                BigDecimal effectivePrice, boolean featured, ProductType type, Long categoryId, String categoryName,
                                String categorySlug, Long subcategoryId, String subcategoryName, List<String> images,
                                List<String> spinImages,
                                List<BigDecimal> lengths, List<VariantView> variants, double rating, long reviews) {
    }

    public record HomeView(List<ProductCard> slides, List<ProductCard> featured) {
    }

    public record CartLine(Long id, Long productId, String name, String image, String options, int quantity,
                           BigDecimal unitPrice, BigDecimal lineTotal, boolean available) {
    }

    /** hasFabric is true when the cart has than kapor, which is delivered by a courier of the customer's choice. */
    public record CartView(List<CartLine> lines, BigDecimal subtotal, int count, boolean canCheckout, boolean hasFabric) {
    }

    public record OrderItemView(Long productId, String name, String image, String options, int quantity,
                                BigDecimal unitPrice, BigDecimal lineTotal) {
    }

    /** A value with the text to show for it. */
    public record Choice(String value, String label) {
    }

    public record OrderView(Long id, String orderNumber, Choice status, Choice paymentMethod, Choice paymentStatus,
                            String transactionId, String customerName, String customerEmail, String recipientName, String phone,
                            String district, String area, String address, String note, String courier, BigDecimal subtotal, BigDecimal deliveryFee,
                            BigDecimal onlineCharge, BigDecimal total, Instant createdAt, List<OrderItemView> items,
                            List<Choice> nextStatuses, List<Choice> nextPaymentStatuses) {

        public static OrderView of(Order o) {
            boolean waitsForPayment = o.getPaymentMethod().isOnline() && o.getPaymentStatus() != PaymentStatus.PAID;
            return new OrderView(o.getId(), o.getOrderNumber(), choice(o.getStatus()),
                    new Choice(o.getPaymentMethod().name(), o.getPaymentMethod().getLabel()), choice(o.getPaymentStatus()),
                    o.getTransactionId(), o.getUser().getName(), o.getUser().getEmail(), o.getRecipientName(), o.getPhone(),
                    o.getDistrict(), o.getArea(), o.getAddress(), o.getNote(), o.getCourier(), o.getSubtotal(), o.getDeliveryFee(),
                    o.getOnlineCharge(), o.getTotal(), o.getCreatedAt(),
                    o.getItems().stream().map(i -> new OrderItemView(i.getProductId(), i.getProductName(), i.getImageUrl(),
                            i.getOptions(), i.getQuantity(), i.getUnitPrice(), i.getLineTotal())).toList(),
                    o.getStatus().nextStatuses().stream().filter(s -> s == OrderStatus.CANCELLED || !waitsForPayment)
                            .map(OrderView::choice).toList(),
                    o.getPaymentStatus().nextStatuses().stream().map(OrderView::choice).toList());
        }

        private static Choice choice(OrderStatus s) {
            return new Choice(s.name(), s.getLabel());
        }

        private static Choice choice(PaymentStatus s) {
            return new Choice(s.name(), s.getLabel());
        }
    }

    public record ReviewView(Long id, Long productId, String productName, String customerName, int rating, String comment, Instant createdAt) {
    }

    /** mine is the user's own review; canReview is true after the product was delivered to this user. */
    public record ReviewsView(double rating, long total, PageView<ReviewView> page, ReviewView mine, boolean canReview) {
    }

    /** ai is false when the shop's own ranking gave the answer. */
    public record AdviceView(boolean ai, String reason, ProductCard best, List<ProductCard> others) {
    }

    public record SupportView(Long id, SupportRequest.Type type, SupportRequest.Status status, String orderNumber, Long orderId,
                              String customerName, String productName, String reason, String description, String phone,
                              String answer, Instant createdAt) {
        public static SupportView of(SupportRequest r) {
            return new SupportView(r.getId(), r.getType(), r.getStatus(), r.getOrder().getOrderNumber(), r.getOrder().getId(),
                    r.getUser().getName(), r.getProductName(), r.getReason(), r.getDescription(), r.getPhone(), r.getAnswer(),
                    r.getCreatedAt());
        }
    }

    public record DashboardView(long products, long orders, long customers, long pendingOrders, long paymentsToCheck,
                                long openRequests, boolean defaultPassword, List<OrderView> latestOrders) {
    }

    /** message is always set; fields has a message per form field. */
    public record ErrorView(String message, java.util.Map<String, String> fields) {
    }
}
