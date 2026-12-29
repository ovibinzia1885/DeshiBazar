package com.deshibazar.shop.dto;

import jakarta.validation.constraints.*;

public class RegistrationForm {

    @NotBlank(message = "Enter your name")
    @Size(max = 100, message = "Name can have up to 100 characters")
    private String name;

    @NotBlank(message = "Enter your email address")
    @Email(message = "Enter a valid email address")
    @Size(max = 150, message = "Email can have up to 150 characters")
    private String email;

    @NotBlank(message = "Enter your phone number")
    @Pattern(regexp = "^$|" + Patterns.PHONE, message = Patterns.PHONE_MESSAGE)
    private String phone;

    @NotNull(message = "Enter a password")
    @Size(min = 8, max = 64, message = "Password must have 8 to 64 characters")
    private String password;

    private String confirmPassword;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
