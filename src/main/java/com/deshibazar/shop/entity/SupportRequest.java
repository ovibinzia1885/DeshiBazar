package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.time.Instant;

/** A complaint about a product, or a request to return it. */
@Entity
@Table(name = "support_requests")
public class SupportRequest {

    public enum Type { COMPLAINT, RETURN }

    public enum Status { OPEN, IN_PROGRESS, APPROVED, REJECTED, CLOSED }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Type type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.OPEN;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(nullable = false, length = 150)
    private String productName;

    @Column(nullable = false, length = 100)
    private String reason;

    @Column(nullable = false, length = 1000)
    private String description;

    @Column(nullable = false, length = 20)
    private String phone;

    /** Shown to the customer. */
    @Column(length = 1000)
    private String answer;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected SupportRequest() {
    }

    public SupportRequest(Type type, Order order, String productName, String reason, String description, String phone) {
        this.type = type;
        this.order = order;
        this.user = order.getUser();
        this.productName = productName;
        this.reason = reason;
        this.description = description;
        this.phone = phone;
    }

    public void answer(Status newStatus, String newAnswer) {
        this.status = newStatus;
        this.answer = newAnswer;
    }

    public Long getId() { return id; }
    public Type getType() { return type; }
    public Status getStatus() { return status; }
    public Order getOrder() { return order; }
    public User getUser() { return user; }
    public String getProductName() { return productName; }
    public String getReason() { return reason; }
    public String getDescription() { return description; }
    public String getPhone() { return phone; }
    public String getAnswer() { return answer; }
    public Instant getCreatedAt() { return createdAt; }
}
