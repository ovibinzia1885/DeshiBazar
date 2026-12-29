package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 2000)
    private String description;

    /** Price of one piece, or of one yard for fabric. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(precision = 10, scale = 2)
    private BigDecimal discountPrice;

    /** Pieces, or yards for fabric. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal stock;

    @Column(length = 60)
    private String fabricType;

    @Column(nullable = false)
    private boolean featured;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @ElementCollection
    @CollectionTable(name = "product_images", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "url", nullable = false)
    private List<String> images = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "product_colours", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "colour", nullable = false, length = 40)
    private List<String> colours = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "product_sizes", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "size_label", nullable = false, length = 20)
    private List<String> sizes = new ArrayList<>();

    /** Lengths in yards that the customer can choose; fabric only. */
    @ElementCollection
    @CollectionTable(name = "product_lengths", joinColumns = @JoinColumn(name = "product_id"))
    @OrderColumn(name = "position")
    @Column(name = "yards", nullable = false, precision = 5, scale = 2)
    private List<BigDecimal> lengths = new ArrayList<>();

    /** Price of one piece or one yard after discount. */
    public BigDecimal effectivePrice() {
        return discountPrice != null ? discountPrice : price;
    }

    public void replaceOptions(List<String> newColours, List<String> newSizes, List<BigDecimal> newLengths) {
        colours.clear();
        colours.addAll(newColours);
        sizes.clear();
        sizes.addAll(newSizes);
        lengths.clear();
        lengths.addAll(newLengths);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }
    public BigDecimal getDiscountPrice() { return discountPrice; }
    public void setDiscountPrice(BigDecimal discountPrice) { this.discountPrice = discountPrice; }
    public BigDecimal getStock() { return stock; }
    public void setStock(BigDecimal stock) { this.stock = stock; }
    public String getFabricType() { return fabricType; }
    public void setFabricType(String fabricType) { this.fabricType = fabricType; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public Instant getCreatedAt() { return createdAt; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public List<String> getImages() { return images; }
    public List<String> getColours() { return colours; }
    public List<String> getSizes() { return sizes; }
    public List<BigDecimal> getLengths() { return lengths; }
}
