package com.deshibazar.shop.service;

import com.deshibazar.shop.dto.Requests.CartAdd;
import com.deshibazar.shop.dto.Views.CartLine;
import com.deshibazar.shop.dto.Views.CartView;
import com.deshibazar.shop.entity.Cart;
import com.deshibazar.shop.entity.CartItem;
import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.entity.ProductVariant;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.CartRepository;
import com.deshibazar.shop.repository.ProductVariantRepository;
import com.deshibazar.shop.repository.UserRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class CartService {

    public static final int MAX_QUANTITY = 20;

    private final CartRepository carts;
    private final ProductVariantRepository variants;
    private final UserRepository users;

    public CartService(CartRepository carts, ProductVariantRepository variants, UserRepository users) {
        this.carts = carts;
        this.variants = variants;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public CartView view(CartOwner owner) {
        List<CartItem> items = find(owner).map(Cart::getItems).orElse(List.of());
        Map<Long, BigDecimal> needed = items.stream().collect(Collectors.groupingBy(i -> i.getVariant().getId(),
                Collectors.reducing(BigDecimal.ZERO, CartItem::stockNeeded, BigDecimal::add)));
        List<CartLine> lines = items.stream().map(i -> {
            Product product = i.getVariant().getProduct();
            boolean enough = needed.get(i.getVariant().getId()).compareTo(i.getVariant().getStock()) <= 0;
            return new CartLine(i.getId(), product.getId(), product.getName(), ProductService.mainImage(product), describe(i),
                    i.getQuantity(), i.unitPrice(), i.lineTotal(), enough && lengthOffered(i));
        }).toList();
        return new CartView(lines, lines.stream().map(CartLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add),
                lines.stream().mapToInt(CartLine::quantity).sum(),
                !lines.isEmpty() && lines.stream().allMatch(CartLine::available),
                items.stream().anyMatch(CartItem::isFabric));
    }

    @Transactional(readOnly = true)
    public long count(CartOwner owner) {
        if (owner.userId() != null) {
            return carts.countItemsByUserId(owner.userId());
        }
        return owner.guestToken() == null ? 0 : carts.countItemsByGuestToken(owner.guestToken());
    }

    public void add(CartOwner owner, CartAdd data) {
        ProductVariant variant = variants.findById(data.variantId())
                .orElseThrow(() -> new NotFoundException("No variant " + data.variantId()));
        BigDecimal length = chooseLength(data.length(), variant.getProduct().getLengths());
        int quantity = data.quantity() == null ? 1 : data.quantity();
        if (quantity < 1) {
            throw new ShopException("Quantity must be at least 1");
        }
        Cart cart = find(owner).orElseGet(() -> carts.save(owner.userId() != null
                ? Cart.forUser(users.getReferenceById(owner.userId()))
                : Cart.forGuest(owner.guestToken())));
        CartItem item = sameLine(cart, variant.getId(), length);
        if (item == null) {
            item = new CartItem(cart, variant, length, 0);
        }
        long wanted = (long) item.getQuantity() + quantity;
        checkQuantity(cart, item, wanted);
        item.setQuantity((int) wanted);
        if (item.getId() == null) {
            cart.getItems().add(item);
        }
        cart.touch();
    }

    public void changeQuantity(CartOwner owner, Long itemId, int quantity) {
        if (quantity < 1) {
            remove(owner, itemId);
            return;
        }
        CartItem item = findItem(owner, itemId);
        checkQuantity(item.getCart(), item, quantity);
        item.setQuantity(quantity);
        item.getCart().touch();
    }

    public void remove(CartOwner owner, Long itemId) {
        CartItem item = findItem(owner, itemId);
        Cart cart = item.getCart();
        cart.getItems().remove(item);
        cart.touch();
    }

    /** Moves a guest's cart into the user's cart. Quantities are limited to what is in stock. */
    public void merge(String guestToken, Long userId) {
        Cart guest = guestToken == null ? null : carts.findByGuestToken(guestToken).orElse(null);
        if (guest == null) {
            return;
        }
        Cart cart = carts.findByUserId(userId).orElseGet(() -> carts.save(Cart.forUser(users.getReferenceById(userId))));
        for (CartItem from : guest.getItems()) {
            CartItem to = sameLine(cart, from.getVariant().getId(), from.getLength());
            if (to == null) {
                to = new CartItem(cart, from.getVariant(), from.getLength(), 0);
            }
            int room = Math.min(MAX_QUANTITY, maxQuantity(cart, to));
            int merged = Math.max(to.getQuantity(), Math.min(to.getQuantity() + from.getQuantity(), room));
            if (merged > 0) {
                to.setQuantity(merged);
                if (to.getId() == null) {
                    cart.getItems().add(to);
                }
            }
        }
        cart.touch();
        carts.delete(guest);
    }

    /** Guests who never came back leave their cart behind. */
    @Scheduled(initialDelayString = "PT1H", fixedDelayString = "PT24H")
    public void deleteOldGuestCarts() {
        carts.deleteAll(carts.findByUserIsNullAndUpdatedAtBefore(Instant.now().minus(Duration.ofDays(7))));
    }

    static String describe(CartItem item) {
        List<String> parts = new ArrayList<>();
        if (!item.getVariant().getColour().isEmpty()) {
            parts.add("Colour: " + item.getVariant().getColour());
        }
        if (!item.getVariant().getSize().isEmpty()) {
            parts.add("Size: " + item.getVariant().getSize());
        }
        if (item.getLength() != null) {
            parts.add("Length: " + ProductService.plain(item.getLength()).toPlainString() + " gaj");
        }
        return String.join(", ", parts);
    }

    /** The admin may have removed the chosen length since it was put in the cart. */
    static boolean lengthOffered(CartItem item) {
        List<BigDecimal> offered = item.getVariant().getProduct().getLengths();
        return item.getLength() == null ? offered.isEmpty()
                : offered.stream().anyMatch(l -> l.compareTo(item.getLength()) == 0);
    }

    private Optional<Cart> find(CartOwner owner) {
        if (owner.userId() != null) {
            return carts.findByUserId(owner.userId());
        }
        return owner.guestToken() == null ? Optional.empty() : carts.findByGuestToken(owner.guestToken());
    }

    private CartItem findItem(CartOwner owner, Long itemId) {
        return find(owner).stream().flatMap(c -> c.getItems().stream()).filter(i -> i.getId().equals(itemId))
                .findFirst().orElseThrow(() -> new ShopException("This item is no longer in your cart"));
    }

    private static CartItem sameLine(Cart cart, Long variantId, BigDecimal length) {
        return cart.getItems().stream().filter(i -> i.sameChoice(variantId, length)).findFirst().orElse(null);
    }

    /** How many units of this line the stock allows, after the other lines with the same colour and size. */
    private static int maxQuantity(Cart cart, CartItem item) {
        BigDecimal others = cart.getItems().stream()
                .filter(i -> i != item && i.getVariant().getId().equals(item.getVariant().getId()))
                .map(CartItem::stockNeeded).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Math.max(0, item.getVariant().getStock().subtract(others)
                .divide(item.stockPerUnit(), 0, RoundingMode.DOWN).intValue());
    }

    private static void checkQuantity(Cart cart, CartItem item, long wanted) {
        if (wanted > MAX_QUANTITY) {
            throw new ShopException("You can buy up to " + MAX_QUANTITY + " of one item");
        }
        int max = maxQuantity(cart, item);
        if (wanted > max) {
            throw new ShopException(max == 0 ? "This colour or size is out of stock"
                    : "Only " + max + " of this item can be bought right now");
        }
    }

    private static BigDecimal chooseLength(BigDecimal chosen, List<BigDecimal> offered) {
        if (offered.isEmpty()) {
            return null;
        }
        return offered.stream().filter(l -> chosen != null && l.compareTo(chosen) == 0).findFirst()
                .orElseThrow(() -> new ShopException("Choose a length"));
    }
}
