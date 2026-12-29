package com.deshibazar.shop.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public class CheckoutForm {

    @NotBlank(message = "Enter the name of the person who receives the order")
    @Size(max = 100, message = "Name can have up to 100 characters")
    private String recipientName;

    @NotBlank(message = "Enter a phone number")
    @Pattern(regexp = "^$|" + Patterns.PHONE, message = Patterns.PHONE_MESSAGE)
    private String phone;

    @NotBlank(message = "Enter the delivery address")
    @Size(max = 300, message = "Address can have up to 300 characters")
    private String address;

    @NotBlank(message = "Enter the city or district")
    @Size(max = 60, message = "City can have up to 60 characters")
    private String city;

    @Size(max = 300, message = "Note can have up to 300 characters")
    private String note;

    /** The total the customer saw. The order is stopped if prices changed in the meantime. */
    private BigDecimal expectedTotal;

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public BigDecimal getExpectedTotal() { return expectedTotal; }
    public void setExpectedTotal(BigDecimal expectedTotal) { this.expectedTotal = expectedTotal; }
}
