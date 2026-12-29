package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

@Entity
@Table(name = "cart_items")
public class CartItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cart_id")
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(length = 40)
    private String colour;

    @Column(name = "size_label", length = 20)
    private String size;

    @Column(name = "yards", precision = 5, scale = 2)
    private BigDecimal length;

    @Column(nullable = false)
    private int quantity;

    protected CartItem() {
    }

    public CartItem(Cart cart, Product product, String colour, String size, BigDecimal length, int quantity) {
        this.cart = cart;
        this.product = product;
        this.colour = colour;
        this.size = size;
        this.length = length;
        this.quantity = quantity;
    }

    public boolean sameChoice(Long productId, String otherColour, String otherSize, BigDecimal otherLength) {
        return product.getId().equals(productId)
                && Objects.equals(colour, otherColour)
                && Objects.equals(size, otherSize)
                && (length == null ? otherLength == null : otherLength != null && length.compareTo(otherLength) == 0);
    }

    /** Pieces, or yards for fabric, taken from the stock by one unit of this line. */
    public BigDecimal stockPerUnit() {
        return length != null ? length : BigDecimal.ONE;
    }

    public BigDecimal stockNeeded() {
        return stockPerUnit().multiply(BigDecimal.valueOf(quantity));
    }

    public BigDecimal unitPrice() {
        return product.effectivePrice().multiply(stockPerUnit()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal lineTotal() {
        return unitPrice().multiply(BigDecimal.valueOf(quantity));
    }

    public Long getId() { return id; }
    public Cart getCart() { return cart; }
    public Product getProduct() { return product; }
    public String getColour() { return colour; }
    public String getSize() { return size; }
    public BigDecimal getLength() { return length; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
}
