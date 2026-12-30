package com.deshibazar.shop.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** The one row with charges and payment numbers that the admin can change. */
@Entity
@Table(name = "shop_settings")
public class ShopSettings {

    public static final Long ID = 1L;

    @Id
    private Long id;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryInsideDhaka;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal deliveryOutsideDhaka;

    /** Added to orders that are paid online, as a percentage of the products. */
    @Column(nullable = false, precision = 5, scale = 2)
    private BigDecimal onlineChargePercent;

    @Column(length = 20)
    private String bkashNumber;

    @Column(length = 20)
    private String nagadNumber;

    protected ShopSettings() {
    }

    public ShopSettings(BigDecimal inside, BigDecimal outside, BigDecimal onlineChargePercent, String bkash, String nagad) {
        this.id = ID;
        update(inside, outside, onlineChargePercent, bkash, nagad);
    }

    public final void update(BigDecimal inside, BigDecimal outside, BigDecimal chargePercent, String bkash, String nagad) {
        this.deliveryInsideDhaka = inside;
        this.deliveryOutsideDhaka = outside;
        this.onlineChargePercent = chargePercent;
        this.bkashNumber = bkash;
        this.nagadNumber = nagad;
    }

    public BigDecimal deliveryFee(String district) {
        return "Dhaka".equals(district) ? deliveryInsideDhaka : deliveryOutsideDhaka;
    }

    /** In whole taka, so that customers can send the exact total. */
    public BigDecimal onlineCharge(PaymentMethod method, BigDecimal subtotal) {
        return method.isOnline() ? subtotal.multiply(onlineChargePercent)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP) : BigDecimal.ZERO;
    }

    /** The number customers send money to, or null when the method does not use one or is not set up. */
    public String numberFor(PaymentMethod method) {
        return switch (method) {
            case BKASH -> bkashNumber;
            case NAGAD -> nagadNumber;
            case CASH_ON_DELIVERY, BANK_CARD -> null;
        };
    }

    public BigDecimal getDeliveryInsideDhaka() { return deliveryInsideDhaka; }
    public BigDecimal getDeliveryOutsideDhaka() { return deliveryOutsideDhaka; }
    public BigDecimal getOnlineChargePercent() { return onlineChargePercent; }
    public String getBkashNumber() { return bkashNumber; }
    public String getNagadNumber() { return nagadNumber; }
}
