package com.deshibazar.shop.service;

import com.deshibazar.shop.config.ShopProperties;
import com.deshibazar.shop.dto.CheckoutForm;
import com.deshibazar.shop.entity.*;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.CartRepository;
import com.deshibazar.shop.repository.OrderRepository;
import com.deshibazar.shop.repository.ProductRepository;
import com.deshibazar.shop.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    @Mock OrderRepository orders;
    @Mock CartRepository carts;
    @Mock ProductRepository products;
    @Mock UserRepository users;
    private OrderService service;
    private final Product fabric = TestData.fabric(2, "300", "10");
    private final Cart cart = Cart.forUser(new User("A", "a@b.c", "01700000000", "x", Role.CUSTOMER));

    @BeforeEach
    void setUp() {
        ShopProperties properties = new ShopProperties("uploads", new BigDecimal("80"), new BigDecimal("3000"),
                new ShopProperties.Seed(false));
        service = new OrderService(orders, carts, products, new CartService(carts, products, users, properties));
        when(carts.lockByUserId(1L)).thenReturn(Optional.of(cart));
        when(products.lockAllById(any())).thenReturn(List.of(fabric));
        cart.getItems().add(new CartItem(cart, fabric, "White", null, new BigDecimal("2.50"), 2));
    }

    private static CheckoutForm form(String expectedTotal) {
        CheckoutForm form = new CheckoutForm();
        form.setRecipientName(" Karim ");
        form.setPhone("+8801712345678");
        form.setAddress("Road 1");
        form.setCity("Dhaka");
        form.setNote("  ");
        form.setExpectedTotal(new BigDecimal(expectedTotal));
        return form;
    }

    private Order place() {
        service.place(1L, form("1580"));
        ArgumentCaptor<Order> saved = ArgumentCaptor.forClass(Order.class);
        verify(orders).save(saved.capture());
        return saved.getValue();
    }

    @Test
    void takesStockCopiesTheItemsAndEmptiesTheCart() {
        Order order = place();
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getPaymentMethod()).isEqualTo(PaymentMethod.CASH_ON_DELIVERY);
        assertThat(order.getTotal()).isEqualByComparingTo("1580");
        assertThat(order.getPhone()).isEqualTo("01712345678");
        assertThat(order.getRecipientName()).isEqualTo("Karim");
        assertThat(order.getNote()).isNull();
        assertThat(order.getItems().getFirst().getOptions()).isEqualTo("Colour: White, Length: 2.5 gaj");
        assertThat(fabric.getStock()).isEqualByComparingTo("5");
        assertThat(cart.getItems()).isEmpty();
    }

    @Test
    void refusesAnEmptyCartMissingStockAndAChangedTotal() {
        assertThatThrownBy(() -> service.place(1L, form("1"))).isInstanceOf(ShopException.class).hasMessageContaining("total");
        fabric.setStock(new BigDecimal("4"));
        assertThatThrownBy(() -> service.place(1L, form("1580"))).isInstanceOf(ShopException.class).hasMessageContaining("no longer available");
        cart.getItems().clear();
        assertThatThrownBy(() -> service.place(1L, form("1580"))).hasMessage("Your cart is empty");
        verify(orders, never()).save(any());
    }

    @Test
    void cancellingReturnsTheStockOnce() {
        Order order = place();
        when(orders.lockById(9L)).thenReturn(Optional.of(order));
        service.changeStatus(9L, OrderStatus.CONFIRMED);
        service.changeStatus(9L, OrderStatus.CANCELLED);
        assertThat(fabric.getStock()).isEqualByComparingTo("10");
        assertThatThrownBy(() -> service.changeStatus(9L, OrderStatus.CANCELLED)).isInstanceOf(ShopException.class);
        assertThat(fabric.getStock()).isEqualByComparingTo("10");
    }

    @Test
    void statusCannotSkipSteps() {
        Order order = place();
        when(orders.lockById(9L)).thenReturn(Optional.of(order));
        assertThatThrownBy(() -> service.changeStatus(9L, OrderStatus.DELIVERED)).isInstanceOf(ShopException.class);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PENDING);
    }
}
