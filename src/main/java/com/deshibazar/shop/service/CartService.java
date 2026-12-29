package com.deshibazar.shop.service;

import com.deshibazar.shop.config.ShopProperties;
import com.deshibazar.shop.dto.AddToCartForm;
import com.deshibazar.shop.dto.CartView;
import com.deshibazar.shop.dto.ProductView;
import com.deshibazar.shop.entity.Cart;
import com.deshibazar.shop.entity.CartItem;
import com.deshibazar.shop.entity.Product;
import com.deshibazar.shop.exception.NotFoundException;
import com.deshibazar.shop.exception.ShopException;
import com.deshibazar.shop.repository.CartRepository;
import com.deshibazar.shop.repository.ProductRepository;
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
    private final ProductRepository products;
    private final UserRepository users;
    private final ShopProperties properties;

    public CartService(CartRepository carts, ProductRepository products, UserRepository users, ShopProperties properties) {
        this.carts = carts;
        this.products = products;
        this.users = users;
        this.properties = properties;
    }

    @Transactional(readOnly = true)
    public CartView view(CartOwner owner) {
        return find(owner).map(this::toView).orElseGet(() -> toView(null));
    }

    @Transactional(readOnly = true)
    public long count(CartOwner owner) {
        if (owner.userId() != null) {
            return carts.countItemsByUserId(owner.userId());
        }
        return owner.guestToken() == null ? 0 : carts.countItemsByGuestToken(owner.guestToken());
    }

    public void add(CartOwner owner, AddToCartForm form) {
        if (form.productId() == null) {
            throw new NotFoundException("No product given");
        }
        Product product = products.findById(form.productId())
                .orElseThrow(() -> new NotFoundException("No product " + form.productId()));
        String colour = choose("colour", form.colour(), product.getColours());
        String size = choose("size", form.size(), product.getSizes());
        BigDecimal length = chooseLength(form.length(), product.getLengths());
        int quantity = form.quantity() == null ? 1 : form.quantity();
        if (quantity < 1) {
            throw new ShopException("Quantity must be at least 1");
        }

        Cart cart = find(owner).orElseGet(() -> carts.save(owner.userId() != null
                ? Cart.forUser(users.getReferenceById(owner.userId()))
                : Cart.forGuest(owner.guestToken())));
        CartItem item = sameLine(cart, product.getId(), colour, size, length);
        if (item == null) {
            item = new CartItem(cart, product, colour, size, length, 0);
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
            CartItem to = sameLine(cart, from.getProduct().getId(), from.getColour(), from.getSize(), from.getLength());
            if (to == null) {
                to = new CartItem(cart, from.getProduct(), from.getColour(), from.getSize(), from.getLength(), 0);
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

    BigDecimal deliveryFee(BigDecimal subtotal) {
        boolean free = subtotal.signum() == 0 || subtotal.compareTo(properties.freeDeliveryFrom()) >= 0;
        return free ? BigDecimal.ZERO : properties.deliveryFee();
    }

    static String describe(CartItem item) {
        List<String> parts = new ArrayList<>();
        if (item.getColour() != null) {
            parts.add("Colour: " + item.getColour());
        }
        if (item.getSize() != null) {
            parts.add("Size: " + item.getSize());
        }
        if (item.getLength() != null) {
            parts.add("Length: " + ProductView.plain(item.getLength()).toPlainString() + " gaj");
        }
        return String.join(", ", parts);
    }

    static String mainImage(Product product) {
        return product.getImages().isEmpty() ? ProductView.NO_IMAGE : product.getImages().getFirst();
    }

    private CartView toView(Cart cart) {
        List<CartItem> items = cart == null ? List.of() : cart.getItems();
        Map<Long, BigDecimal> needed = items.stream().collect(Collectors.groupingBy(i -> i.getProduct().getId(),
                Collectors.reducing(BigDecimal.ZERO, CartItem::stockNeeded, BigDecimal::add)));
        List<CartView.Line> lines = items.stream().map(i -> new CartView.Line(i.getId(), i.getProduct().getId(),
                i.getProduct().getName(), mainImage(i.getProduct()), describe(i), i.getQuantity(), i.unitPrice(),
                i.lineTotal(), stillOffered(i)
                && needed.get(i.getProduct().getId()).compareTo(i.getProduct().getStock()) <= 0)).toList();
        BigDecimal subtotal = lines.stream().map(CartView.Line::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal fee = deliveryFee(subtotal);
        return new CartView(lines, subtotal, fee, subtotal.add(fee));
    }

    /** The admin may have removed the chosen colour, size or length since it was put in the cart. */
    static boolean stillOffered(CartItem item) {
        Product p = item.getProduct();
        boolean colourOk = item.getColour() == null ? p.getColours().isEmpty() : p.getColours().contains(item.getColour());
        boolean sizeOk = item.getSize() == null ? p.getSizes().isEmpty() : p.getSizes().contains(item.getSize());
        boolean lengthOk = item.getLength() == null ? p.getLengths().isEmpty()
                : p.getLengths().stream().anyMatch(l -> l.compareTo(item.getLength()) == 0);
        return colourOk && sizeOk && lengthOk;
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

    private static CartItem sameLine(Cart cart, Long productId, String colour, String size, BigDecimal length) {
        return cart.getItems().stream().filter(i -> i.sameChoice(productId, colour, size, length)).findFirst().orElse(null);
    }

    /** How many units of this line the stock allows, after the other lines with the same product. */
    private static int maxQuantity(Cart cart, CartItem item) {
        BigDecimal others = cart.getItems().stream()
                .filter(i -> i != item && i.getProduct().getId().equals(item.getProduct().getId()))
                .map(CartItem::stockNeeded).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Math.max(0, item.getProduct().getStock().subtract(others)
                .divide(item.stockPerUnit(), 0, RoundingMode.DOWN).intValue());
    }

    private static void checkQuantity(Cart cart, CartItem item, long wanted) {
        if (wanted > MAX_QUANTITY) {
            throw new ShopException("You can buy up to " + MAX_QUANTITY + " of one item");
        }
        int max = maxQuantity(cart, item);
        if (wanted > max) {
            throw new ShopException(max == 0 ? "This item is out of stock"
                    : "Only " + max + " of this item can be bought right now");
        }
    }

    private static String choose(String option, String chosen, List<String> offered) {
        if (offered.isEmpty()) {
            return null;
        }
        if (chosen == null || !offered.contains(chosen)) {
            throw new ShopException("Choose a " + option);
        }
        return chosen;
    }

    private static BigDecimal chooseLength(BigDecimal chosen, List<BigDecimal> offered) {
        if (offered.isEmpty()) {
            return null;
        }
        return offered.stream().filter(l -> chosen != null && l.compareTo(chosen) == 0).findFirst()
                .orElseThrow(() -> new ShopException("Choose a length"));
    }
}
