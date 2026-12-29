package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.CheckoutForm;
import com.deshibazar.shop.dto.OrderView;
import com.deshibazar.shop.entity.*;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.CartRepository;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class OrderService {

    private static final String CODE_CHARACTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final OrderRepository orders;
    private final CartRepository carts;
    private final ProductRepository products;
    private final CartService cartService;
    private final SecureRandom random = new SecureRandom();

    public OrderService(OrderRepository orders, CartRepository carts, ProductRepository products, CartService cartService) {
        this.orders = orders;
        this.carts = carts;
        this.products = products;
        this.cartService = cartService;
    }

    /** Turns the user's cart into an order, takes the stock and empties the cart. Returns the order number. */
    @Transactional
    public String place(Long userId, CheckoutForm form) {
        Cart cart = carts.lockByUserId(userId).filter(c -> !c.getItems().isEmpty())
                .orElseThrow(() -> new ShopException("Your cart is empty"));
        List<Long> productIds = cart.getItems().stream().map(i -> i.getProduct().getId()).distinct().toList();
        products.lockAllById(productIds);

        Order order = new Order(newOrderNumber(), cart.getUser(), form.getRecipientName().strip(),
                UserService.normalisePhone(form.getPhone()), form.getAddress().strip(), form.getCity().strip(),
                form.getNote() == null || form.getNote().isBlank() ? null : form.getNote().strip());
        BigDecimal subtotal = BigDecimal.ZERO;
        for (CartItem item : cart.getItems()) {
            Product product = item.getProduct();
            BigDecimal left = product.getStock().subtract(item.stockNeeded());
            if (!CartService.stillOffered(item) || left.signum() < 0) {
                throw new ShopException("\"" + product.getName() + "\" is no longer available in this quantity or option. "
                        + "Please check your cart.");
            }
            product.setStock(left);
            order.getItems().add(new OrderItem(order, item, CartService.mainImage(product), CartService.describe(item)));
            subtotal = subtotal.add(item.lineTotal());
        }
        order.setAmounts(subtotal, cartService.deliveryFee(subtotal));
        if (form.getExpectedTotal() == null || form.getExpectedTotal().compareTo(order.getTotal()) != 0) {
            throw new ShopException("The total has changed since you opened this page. Please check it and order again.");
        }
        orders.save(order);
        cart.getItems().clear();
        cart.touch();
        return order.getOrderNumber();
    }

    public Page<OrderView> ordersOf(Long userId, int page) {
        return orders.findByUserIdOrderByIdDesc(userId, PageRequest.of(Math.max(page, 0), 10)).map(OrderView::of);
    }

    /** Only the owner finds the order; for everybody else it does not exist. */
    public OrderView orderOf(Long userId, String orderNumber) {
        return orders.findByOrderNumberAndUserId(orderNumber, userId).map(OrderView::of)
                .orElseThrow(() -> new NotFoundException("No order " + orderNumber));
    }

    // ---- Admin ----

    public Page<OrderView> adminList(OrderStatus status, int page) {
        PageRequest request = PageRequest.of(Math.max(page, 0), 15);
        return (status == null ? orders.findAllByOrderByIdDesc(request)
                : orders.findByStatusOrderByIdDesc(status, request)).map(OrderView::of);
    }

    public OrderView adminGet(Long id) {
        return orders.findById(id).map(OrderView::of).orElseThrow(() -> new NotFoundException("No order " + id));
    }

    @Transactional
    public void changeStatus(Long id, OrderStatus status) {
        Order order = orders.lockById(id).orElseThrow(() -> new NotFoundException("No order " + id));
        if (!order.getStatus().nextStatuses().contains(status)) {
            throw new ShopException("An order that is " + order.getStatus().getLabel() + " cannot become " + status.getLabel());
        }
        order.setStatus(status);
        if (status == OrderStatus.CANCELLED) {
            returnStock(order);
        }
    }

    private void returnStock(Order order) {
        List<Long> ids = order.getItems().stream().map(OrderItem::getProductId).distinct().toList();
        Map<Long, Product> found = products.lockAllById(ids).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (OrderItem item : order.getItems()) {
            Product product = found.get(item.getProductId());
            if (product != null) {
                product.setStock(product.getStock().add(item.getStockTaken()));
            }
        }
    }

    private String newOrderNumber() {
        String code = random.ints(6, 0, CODE_CHARACTERS.length())
                .mapToObj(i -> String.valueOf(CODE_CHARACTERS.charAt(i))).collect(Collectors.joining());
        return "DB" + LocalDate.now(OrderView.SHOP_ZONE).format(DateTimeFormatter.ofPattern("yyMMdd")) + "-" + code;
    }
}
