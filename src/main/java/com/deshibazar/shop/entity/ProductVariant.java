package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** One colour and size of a product with its own stock. Colour or size is empty when the product has none. */
@Entity
@Table(name = "product_variants")
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false, length = 40)
    private String colour;

    @Column(name = "size_label", nullable = false, length = 20)
    private String size;

    /** Pieces, or yards (gaj) for fabric. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal stock;

    protected ProductVariant() {
    }

    public ProductVariant(Product product, String colour, String size, BigDecimal stock) {
        this.product = product;
        this.colour = colour;
        this.size = size;
        this.stock = stock;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getColour() { return colour; }
    public String getSize() { return size; }
    public BigDecimal getStock() { return stock; }
    public void setStock(BigDecimal stock) { this.stock = stock; }
}
