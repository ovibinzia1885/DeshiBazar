package com.deshibazar.shop.dto;

import jakarta.validation.constraints.*;

public class ProfileForm {

    @NotBlank(message = "Enter your name")
    @Size(max = 100, message = "Name can have up to 100 characters")
    private String name;

    @NotBlank(message = "Enter your phone number")
    @Pattern(regexp = "^$|" + Patterns.PHONE, message = Patterns.PHONE_MESSAGE)
    private String phone;

    @Size(max = 300, message = "Address can have up to 300 characters")
    private String address;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
}
