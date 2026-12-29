package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** A copy of what was bought, so an order stays correct when the product is changed or deleted. */
@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    /** Not a foreign key: the product may be deleted later. */
    @Column(nullable = false)
    private Long productId;

    @Column(nullable = false, length = 150)
    private String productName;

    @Column(nullable = false)
    private String imageUrl;

    @Column(nullable = false, length = 150)
    private String options;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    /** Returned to the product's stock when the order is cancelled. */
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal stockTaken;

    protected OrderItem() {
    }

    public OrderItem(Order order, CartItem item, String imageUrl, String options) {
        this.order = order;
        this.productId = item.getProduct().getId();
        this.productName = item.getProduct().getName();
        this.imageUrl = imageUrl;
        this.options = options;
        this.quantity = item.getQuantity();
        this.unitPrice = item.unitPrice();
        this.lineTotal = item.lineTotal();
        this.stockTaken = item.stockNeeded();
    }

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public String getImageUrl() { return imageUrl; }
    public String getOptions() { return options; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public BigDecimal getStockTaken() { return stockTaken; }
}
