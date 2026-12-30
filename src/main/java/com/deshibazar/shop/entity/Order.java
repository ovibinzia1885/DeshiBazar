package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String orderNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Column(length = 40)
    private String transactionId;

    @Column(nullable = false, length = 100)
    private String recipientName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(nullable = false, length = 60)
    private String district;

    @Column(nullable = false, length = 100)
    private String area;

    @Column(nullable = false, length = 300)
    private String address;

    @Column(length = 300)
    private String note;

    /** The courier the customer chose. Only orders with than kapor have one. */
    @Column(length = 40)
    private String courier;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryFee;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal onlineCharge;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    protected Order() {
    }

    public Order(String orderNumber, User user, PaymentMethod paymentMethod) {
        this.orderNumber = orderNumber;
        this.user = user;
        this.paymentMethod = paymentMethod;
    }

    public void deliverTo(String recipientName, String phone, String district, String area, String address, String note) {
        this.recipientName = recipientName;
        this.phone = phone;
        this.district = district;
        this.area = area;
        this.address = address;
        this.note = note;
    }

    public void setAmounts(BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal onlineCharge) {
        this.subtotal = subtotal;
        this.deliveryFee = deliveryFee;
        this.onlineCharge = onlineCharge;
        this.total = subtotal.add(deliveryFee).add(onlineCharge);
    }

    public void pay(PaymentStatus newStatus, String newTransactionId) {
        this.paymentStatus = newStatus;
        this.transactionId = newTransactionId;
    }

    public Long getId() { return id; }
    public String getOrderNumber() { return orderNumber; }
    public User getUser() { return user; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }
    public String getTransactionId() { return transactionId; }
    public String getRecipientName() { return recipientName; }
    public String getPhone() { return phone; }
    public String getDistrict() { return district; }
    public String getArea() { return area; }
    public String getAddress() { return address; }
    public String getNote() { return note; }
    public String getCourier() { return courier; }
    public void setCourier(String courier) { this.courier = courier; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getDeliveryFee() { return deliveryFee; }
    public BigDecimal getOnlineCharge() { return onlineCharge; }
    public BigDecimal getTotal() { return total; }
    public Instant getCreatedAt() { return createdAt; }
    public List<OrderItem> getItems() { return items; }
}
