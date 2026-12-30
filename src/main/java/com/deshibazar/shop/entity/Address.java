package com.deshibazar.shop.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "addresses")
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long userId;

    @Column(nullable = false, length = 30)
    private String label;

    @Column(nullable = false, length = 100)
    private String recipientName;

    @Column(nullable = false, length = 20)
    private String phone;

    @Column(nullable = false, length = 60)
    private String district;

    @Column(nullable = false, length = 100)
    private String area;

    @Column(nullable = false, length = 300)
    private String details;

    @Column(nullable = false)
    private boolean defaultAddress;

    protected Address() {
    }

    public Address(Long userId) {
        this.userId = userId;
    }

    public void update(String label, String recipientName, String phone, String district, String area, String details) {
        this.label = label;
        this.recipientName = recipientName;
        this.phone = phone;
        this.district = district;
        this.area = area;
        this.details = details;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getLabel() { return label; }
    public String getRecipientName() { return recipientName; }
    public String getPhone() { return phone; }
    public String getDistrict() { return district; }
    public String getArea() { return area; }
    public String getDetails() { return details; }
    public boolean isDefaultAddress() { return defaultAddress; }
    public void setDefaultAddress(boolean defaultAddress) { this.defaultAddress = defaultAddress; }
}
