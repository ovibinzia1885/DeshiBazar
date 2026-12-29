package com.deshibazar.shop.service;

import com.deshibazar.shop.config.ShopProperties;
import com.deshibazar.shop.dto.AddToCartForm;
import com.deshibazar.shop.dto.CartView;
import com.deshibazar.shop.entity.Cart;
import com.deshibazar.shop.entity.CartItem;
import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.Role;
import com.deshibazar.shop.entity.User;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.CartRepository;
import com.deshibazar.shop.repository.ProductRepository;
import com.deshibazar.shop.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CartServiceTest {

    private static final CartOwner GUEST = new CartOwner(null, "token");

    @Mock CartRepository carts;
    @Mock ProductRepository products;
    @Mock UserRepository users;
    private CartService service;
    private final Cart cart = Cart.forGuest("token");
    private final Product panjabi = TestData.panjabi(1, "1000", "800", "5");
    private final Product fabric = TestData.fabric(2, "300", "10");

    @BeforeEach
    void setUp() {
        service = new CartService(carts, products, users, new ShopProperties("uploads", new BigDecimal("80"),
                new BigDecimal("3000"), new ShopProperties.Seed(false)));
        when(carts.findByGuestToken("token")).thenReturn(Optional.of(cart));
        when(products.findById(1L)).thenReturn(Optional.of(panjabi));
        when(products.findById(2L)).thenReturn(Optional.of(fabric));
    }

    private static AddToCartForm panjabiForm(String colour, String size, int quantity) {
        return new AddToCartForm(1L, colour, size, null, quantity);
    }

    private static AddToCartForm fabricForm(String length, int quantity) {
        return new AddToCartForm(2L, "White", null, new BigDecimal(length), quantity);
    }

    @Test
    void usesTheDiscountPriceAndAddsTheDeliveryFee() {
        service.add(GUEST, panjabiForm("White", "M", 2));
        CartView view = service.view(GUEST);
        assertThat(view.subtotal()).isEqualByComparingTo("1600");
        assertThat(view.deliveryFee()).isEqualByComparingTo("80");
        assertThat(view.total()).isEqualByComparingTo("1680");
        assertThat(view.lines().getFirst().options()).isEqualTo("Colour: White, Size: M");
    }

    @Test
    void deliveryIsFreeFromTheLimit() {
        assertThat(service.deliveryFee(new BigDecimal("2999.99"))).isEqualByComparingTo("80");
        assertThat(service.deliveryFee(new BigDecimal("3000"))).isEqualByComparingTo("0");
        assertThat(service.deliveryFee(BigDecimal.ZERO)).isEqualByComparingTo("0");
    }

    @Test
    void fabricPriceFollowsTheChosenLength() {
        service.add(GUEST, fabricForm("2.5", 2));
        CartView.Line line = service.view(GUEST).lines().getFirst();
        assertThat(line.unitPrice()).isEqualByComparingTo("750");
        assertThat(line.lineTotal()).isEqualByComparingTo("1500");
        assertThat(line.options()).contains("2.5 gaj");
    }

    @Test
    void sameChoiceIsOneLineAndAnotherSizeIsAnotherLine() {
        service.add(GUEST, panjabiForm("White", "M", 1));
        ReflectionTestUtils.setField(cart.getItems().getFirst(), "id", 1L);
        service.add(GUEST, panjabiForm("White", "M", 2));
        service.add(GUEST, panjabiForm("White", "S", 1));
        assertThat(cart.getItems()).extracting(CartItem::getQuantity).containsExactly(3, 1);
    }

    @Test
    void stockIsSharedByAllLinesOfAProduct() {
        service.add(GUEST, panjabiForm("White", "M", 3));
        assertThatThrownBy(() -> service.add(GUEST, panjabiForm("Black", "S", 3)))
                .isInstanceOf(ShopException.class).hasMessageContaining("Only 2");
        assertThat(cart.getItems()).hasSize(1);
    }

    @Test
    void fabricStockIsCountedInYards() {
        assertThatThrownBy(() -> service.add(GUEST, fabricForm("3", 4)))
                .isInstanceOf(ShopException.class).hasMessageContaining("Only 3");
        service.add(GUEST, fabricForm("2.5", 4));
        assertThat(cart.getItems().getFirst().stockNeeded()).isEqualByComparingTo("10");
    }

    @Test
    void refusesOptionsThatAreMissingOrNotOffered() {
        assertThatThrownBy(() -> service.add(GUEST, panjabiForm(null, "M", 1))).hasMessage("Choose a colour");
        assertThatThrownBy(() -> service.add(GUEST, panjabiForm("White", "XXXL", 1))).hasMessage("Choose a size");
        assertThatThrownBy(() -> service.add(GUEST, fabricForm("0.1", 1))).hasMessage("Choose a length");
        assertThatThrownBy(() -> service.add(GUEST, panjabiForm("White", "M", 0))).isInstanceOf(ShopException.class);
        assertThatThrownBy(() -> service.add(GUEST, panjabiForm("White", "M", Integer.MAX_VALUE))).isInstanceOf(ShopException.class);
        assertThatThrownBy(() -> service.add(GUEST, new AddToCartForm(99L, null, null, null, 1)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void cartOfAnotherPersonCannotBeChanged() {
        service.add(GUEST, panjabiForm("White", "M", 1));
        ReflectionTestUtils.setField(cart.getItems().getFirst(), "id", 7L);
        assertThatThrownBy(() -> service.remove(new CartOwner(null, "other"), 7L)).isInstanceOf(ShopException.class);
        assertThat(cart.getItems()).hasSize(1);
    }

    @Test
    void lineIsUnavailableWhenStockOrOptionIsGone() {
        service.add(GUEST, panjabiForm("White", "M", 2));
        panjabi.setStock(BigDecimal.ONE);
        assertThat(service.view(GUEST).canCheckout()).isFalse();
        panjabi.setStock(BigDecimal.TEN);
        assertThat(service.view(GUEST).canCheckout()).isTrue();
        panjabi.getSizes().remove("M");
        assertThat(service.view(GUEST).canCheckout()).isFalse();
    }

    @Test
    void mergeAddsQuantitiesUpToTheStock() {
        User user = new User("A", "a@b.c", "01700000000", "x", Role.CUSTOMER);
        Cart own = Cart.forUser(user);
        CartItem existing = new CartItem(own, panjabi, "White", "M", null, 3);
        ReflectionTestUtils.setField(existing, "id", 1L);
        own.getItems().add(existing);
        when(carts.findByUserId(5L)).thenReturn(Optional.of(own));
        cart.getItems().add(new CartItem(cart, panjabi, "White", "M", null, 4));
        cart.getItems().add(new CartItem(cart, fabric, "White", null, new BigDecimal("3.00"), 1));

        service.merge("token", 5L);

        assertThat(own.getItems()).extracting(CartItem::getQuantity).containsExactly(5, 1);
        verify(carts).delete(cart);
    }
}
