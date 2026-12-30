package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Requests.Checkout;
import com.deshibazar.shop.dto.Views.OrderView;
import com.deshibazar.shop.dto.Views.PageView;
import com.deshibazar.shop.entity.*;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.AddressRepository;
import com.deshibazar.shop.repository.CartRepository;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.ProductVariantRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final String CODE_CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final OrderRepository orders;
    private final CartRepository carts;
    private final ProductVariantRepository variants;
    private final AddressRepository addresses;
    private final SettingsService settingsService;
    private final CourierService courierService;
    private final SecureRandom random = new SecureRandom();

    public OrderService(OrderRepository orders, CartRepository carts, ProductVariantRepository variants,
                        AddressRepository addresses, SettingsService settingsService, CourierService courierService) {
        this.orders = orders;
        this.carts = carts;
        this.variants = variants;
        this.addresses = addresses;
        this.settingsService = settingsService;
        this.courierService = courierService;
    }

    /** Turns the user's cart into an order, takes the stock and empties the cart. Returns the order number. */
    @Transactional
    public String place(Long userId, Checkout data) {
        Cart cart = carts.lockByUserId(userId).filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new ShopException("Your cart is empty"));
        Address to = addresses.findByIdAndUserId(data.addressId(), userId)
                .orElseThrow(() -> new ShopException("addressId", "Choose a delivery address"));
        ShopSettings settings = settingsService.get();
        PaymentMethod method = data.paymentMethod();
        if (!settingsService.isAvailable(method, settings)) {
            throw new ShopException("paymentMethod", method.getLabel() + " is not available right now");
        }
        Courier courier = cart.getItems().stream().anyMatch(CartItem::isFabric) ? courierService.choose(data.courierId()) : null;
        variants.lockAllById(cart.getItems().stream().map(i -> i.getVariant().getId()).distinct().toList());

        Order order = new Order(newOrderNumber(), cart.getUser(), method);
        order.deliverTo(to.getRecipientName(), to.getPhone(), to.getDistrict(), to.getArea(), to.getDetails(),
                data.note() == null || data.note().isBlank() ? null : data.note().strip());
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            ProductVariant variant = item.getVariant();
            BigDecimal left = variant.getStock().subtract(item.stockNeeded());
            if (!CartService.lengthOffered(item) || left.signum() < 0) {
                throw new ShopException("\"" + variant.getProduct().getName() + "\" is no longer available in this quantity. "
                        + "Please check your cart.");
            }
            variant.setStock(left);
            order.getItems().add(new OrderItem(order, item, ProductService.mainImage(variant.getProduct()), CartService.describe(item)));
            subtotal = subtotal.add(item.lineTotal());
        }
        BigDecimal deliveryFee = settings.deliveryFee(to.getDistrict());
        if (courier != null) {
            order.setCourier(courier.getName());
            deliveryFee = courier.deliveryFee(to.getDistrict());
        }
        order.setAmounts(subtotal, deliveryFee, settings.onlineCharge(method, subtotal));
        if (data.expectedTotal() == null || data.expectedTotal().compareTo(order.getTotal()) != 0) {
            throw new ShopException("The total has changed since you opened this page. Please check it and order again.");
        }
        if (method.isMobile()) {
            order.pay(PaymentStatus.SUBMITTED, checkTransaction(method, data.transactionId()));
        }
        orders.saveAndFlush(order);
        cart.getItems().clear();
        cart.touch();
        return order.getOrderNumber();
    }

    /** A new transaction ID after the shop could not find the first one. */
    @Transactional
    public void resubmitTransaction(Long userId, String number, String transactionId) {
        Order order = lock(userId, number);
        if (order.getPaymentStatus() != PaymentStatus.REJECTED || order.getStatus() == OrderStatus.CANCELLED) {
            throw new ShopException("This order does not need a new transaction ID");
        }
        order.pay(PaymentStatus.SUBMITTED, checkTransaction(order.getPaymentMethod(), transactionId));
    }

    /** The result of the simulated card page. No card data is ever asked for or sent. */
    @Transactional
    public void finishTestCardPayment(Long userId, String number, boolean success) {
        Order order = lock(userId, number);
        if (!settingsService.isAvailable(PaymentMethod.BANK_CARD, settingsService.get())
                || order.getPaymentMethod() != PaymentMethod.BANK_CARD || order.getPaymentStatus() != PaymentStatus.UNPAID
                || order.getStatus() == OrderStatus.CANCELLED) {
            throw new ShopException("This order cannot be paid by card");
        }
        if (success) {
            order.pay(PaymentStatus.PAID, "TEST-" + newCode(10));
        }
    }

    private String checkTransaction(PaymentMethod method, String transactionId) {
        String id = transactionId == null ? "" : transactionId.strip().toUpperCase(Locale.ROOT);
        if (!id.matches("[A-Z0-9]{8,12}")) {
            throw new ShopException("transactionId", "Enter the transaction ID from the " + method.getLabel() + " message (8 to 12 letters and digits)");
        }
        if (orders.existsByPaymentMethodAndTransactionId(method, id)) {
            throw new ShopException("transactionId", "This transaction ID was already used");
        }
        return id;
    }

    public PageView<OrderView> ordersOf(Long userId, int page) {
        return PageView.of(orders.findByUserIdOrderByIdDesc(userId, PageRequest.of(Math.max(page, 0), 10)).map(OrderView::of));
    }

    /** Only the owner finds the order; for everybody else it does not exist. */
    public OrderView orderOf(Long userId, String number) {
        return orders.findByOrderNumberAndUserId(number, userId).map(OrderView::of)
                .orElseThrow(() -> new NotFoundException("No order " + number));
    }

    // ---- Admin ----

    public PageView<OrderView> adminList(OrderStatus status, int page) {
        PageRequest request = PageRequest.of(Math.max(page, 0), 20);
        return PageView.of((status == null ? orders.findAllByOrderByIdDesc(request)
                : orders.findByStatusOrderByIdDesc(status, request)).map(OrderView::of));
    }

    public OrderView adminGet(Long id) {
        return orders.findById(id).map(OrderView::of).orElseThrow(() -> new NotFoundException("No order " + id));
    }

    @Transactional
    public void changeStatus(Long id, OrderStatus status) {
        Order order = lock(id);
        if (!order.getStatus().nextStatuses().contains(status)) {
            throw new ShopException("An order that is " + order.getStatus().getLabel() + " cannot become " + status.getLabel());
        }
        if (status == OrderStatus.CANCELLED) {
            returnStock(order);
            if (order.getPaymentStatus() == PaymentStatus.PAID) {
                order.setPaymentStatus(PaymentStatus.REFUND_DUE);
            }
        } else if (order.getPaymentMethod().isOnline() && order.getPaymentStatus() != PaymentStatus.PAID) {
            throw new ShopException("Check the payment of this order first");
        } else if (status == OrderStatus.DELIVERED && order.getPaymentMethod() == PaymentMethod.CASH_ON_DELIVERY) {
            order.setPaymentStatus(PaymentStatus.PAID);
        }
        order.setStatus(status);
    }

    @Transactional
    public void changePayment(Long id, PaymentStatus status) {
        Order order = lock(id);
        if (!order.getPaymentStatus().nextStatuses().contains(status)) {
            throw new ShopException("A payment that is \"" + order.getPaymentStatus().getLabel() + "\" cannot become \"" + status.getLabel() + "\"");
        }
        boolean paidButCancelled = status == PaymentStatus.PAID && order.getStatus() == OrderStatus.CANCELLED;
        order.setPaymentStatus(paidButCancelled ? PaymentStatus.REFUND_DUE : status);
    }

    private void returnStock(Order order) {
        List<Long> ids = order.getItems().stream().map(OrderItem::getVariantId).filter(Objects::nonNull).distinct().toList();
        Map<Long, ProductVariant> found = variants.lockAllById(ids).stream()
                .collect(Collectors.toMap(ProductVariant::getId, Function.identity()));
        for (OrderItem item : order.getItems()) {
            ProductVariant variant = item.getVariantId() == null ? null : found.get(item.getVariantId());
            if (variant != null) {
                variant.setStock(variant.getStock().add(item.getStockTaken()));
            }
        }
    }

    private Order lock(Long id) {
        return orders.lockById(id).orElseThrow(() -> new NotFoundException("No order " + id));
    }

    private Order lock(Long userId, String number) {
        return orders.lockByNumber(number, userId).orElseThrow(() -> new NotFoundException("No order " + number));
    }

    private String newOrderNumber() {
        return "DB" + LocalDate.now(ZoneId.of("Asia/Dhaka")).format(DateTimeFormatter.ofPattern("yyMMdd")) + "-" + newCode(6);
    }

    private String newCode(int length) {
        return random.ints(length, 0, CODE_CHARACTERS.length())
                .mapToObj(i -> String.valueOf(CODE_CHARACTERS.charAt(i))).collect(Collectors.joining());
    }
}
