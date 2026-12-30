package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;

/** A courier service that delivers than kapor, with its delivery charges. Managed by the admin. */
@Entity
@Table(name = "couriers")
public class Courier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal insideDhaka;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal outsideDhaka;

    /** Customers can only choose an active courier. */
    @Column(nullable = false)
    private boolean active;

    public Courier() {
    }

    public void update(String name, BigDecimal insideDhaka, BigDecimal outsideDhaka, boolean active) {
        this.name = name;
        this.insideDhaka = insideDhaka;
        this.outsideDhaka = outsideDhaka;
        this.active = active;
    }

    public BigDecimal deliveryFee(String district) {
        return "Dhaka".equals(district) ? insideDhaka : outsideDhaka;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public BigDecimal getInsideDhaka() { return insideDhaka; }
    public BigDecimal getOutsideDhaka() { return outsideDhaka; }
    public boolean isActive() { return active; }
}
