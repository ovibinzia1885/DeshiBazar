package com.deshibazar.shop.dto;

import com.deshibazar.shop.entity.OrderStatus;
import com.deshibazar.shop.entity.PaymentMethod;
import com.deshibazar.shop.entity.PaymentStatus;
import com.deshibazar.shop.entity.SupportRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/** What the browser sends. */
public final class Requests {

    private static final String PHONE = "^$|^\\s*(\\+?88)?01[3-9]\\d{8}\\s*$";
    private static final String PHONE_MESSAGE = "Enter a valid mobile number, for example 01712345678";

    private Requests() {
    }

    public record Registration(
            @NotBlank(message = "Enter your name") @Size(max = 100, message = "Name can have up to 100 characters") String name,
            @NotBlank(message = "Choose a username")
            @Pattern(regexp = "^$|^\\s*[A-Za-z][A-Za-z0-9._]{2,29}\\s*$", message = "Use 3 to 30 letters, digits, dots or underscores, starting with a letter") String username,
            /** Optional. */ @Email(message = "Enter a valid email address")
            @Size(max = 150, message = "Email can have up to 150 characters") String email,
            @NotBlank(message = "Enter your phone number") @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String phone,
            @NotNull(message = "Enter a password") @Size(min = 8, max = 64, message = "Password must have 8 to 64 characters") String password,
            String confirmPassword) {
    }

    public record Profile(
            @NotBlank(message = "Enter your name") @Size(max = 100, message = "Name can have up to 100 characters") String name,
            @NotBlank(message = "Enter your phone number") @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String phone) {
    }

    public record PasswordChange(
            String currentPassword,
            @NotNull(message = "Enter a new password") @Size(min = 8, max = 64, message = "Password must have 8 to 64 characters") String newPassword,
            String confirmPassword) {
    }

    public record AddressData(
            @NotBlank(message = "Give the address a name, for example Home") @Size(max = 30, message = "Up to 30 characters") String label,
            @NotBlank(message = "Enter the name of the receiver") @Size(max = 100, message = "Up to 100 characters") String recipientName,
            @NotBlank(message = "Enter a phone number") @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String phone,
            @NotBlank(message = "Choose a district") String district,
            @NotBlank(message = "Enter the area or thana") @Size(max = 100, message = "Up to 100 characters") String area,
            @NotBlank(message = "Enter house, road and other details") @Size(max = 300, message = "Up to 300 characters") String details,
            boolean defaultAddress) {
    }

    public record CartAdd(@NotNull(message = "Choose a colour and size") Long variantId, BigDecimal length, Integer quantity) {
    }

    public record Quantity(int quantity) {
    }

    public record Checkout(
            @NotNull(message = "Choose a delivery address") Long addressId,
            @Size(max = 300, message = "Up to 300 characters") String note,
            @NotNull(message = "Choose how you want to pay") PaymentMethod paymentMethod,
            String transactionId,
            /** Only for an order with than kapor. */ Long courierId,
            BigDecimal expectedTotal) {
    }

    public record Transaction(String transactionId) {
    }

    public record CardResult(boolean success) {
    }

    public record ReviewData(
            @Min(value = 1, message = "Choose 1 to 5 stars") @Max(value = 5, message = "Choose 1 to 5 stars") int rating,
            @NotBlank(message = "Write a few words") @Size(max = 1000, message = "Up to 1000 characters") String comment) {
    }

    public record Question(
            @NotBlank(message = "Write a product name or what you need") @Size(max = 200, message = "Up to 200 characters") String query) {
    }

    public record Support(
            @NotNull(message = "Choose complaint or return") SupportRequest.Type type,
            @NotBlank(message = "Enter the order number") String orderNumber,
            @NotBlank(message = "Choose the product") String productName,
            @NotBlank(message = "Choose a reason") @Size(max = 100, message = "Up to 100 characters") String reason,
            @NotBlank(message = "Describe the problem") @Size(max = 1000, message = "Up to 1000 characters") String description,
            @NotBlank(message = "Enter a phone number") @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String phone) {
    }

    public record SupportAnswer(@NotNull SupportRequest.Status status, @Size(max = 1000, message = "Up to 1000 characters") String answer) {
    }

    public record StatusChange(@NotNull OrderStatus status) {
    }

    public record PaymentChange(@NotNull PaymentStatus status) {
    }

    public record SubcategoryData(
            @NotNull(message = "Choose a category") Long categoryId,
            @NotBlank(message = "Enter a name") @Size(max = 60, message = "Up to 60 characters") String name) {
    }

    public record CourierData(
            @NotBlank(message = "Enter a name") @Size(max = 40, message = "Up to 40 characters") String name,
            @NotNull(message = "Enter an amount") @DecimalMin(value = "0", message = "Cannot be negative") @DecimalMax(value = "10000", message = "Up to 10000") BigDecimal insideDhaka,
            @NotNull(message = "Enter an amount") @DecimalMin(value = "0", message = "Cannot be negative") @DecimalMax(value = "10000", message = "Up to 10000") BigDecimal outsideDhaka,
            boolean active) {
    }

    public record Settings(
            @NotNull(message = "Enter an amount") @DecimalMin(value = "0", message = "Cannot be negative") @DecimalMax(value = "10000", message = "Up to 10000") BigDecimal deliveryInsideDhaka,
            @NotNull(message = "Enter an amount") @DecimalMin(value = "0", message = "Cannot be negative") @DecimalMax(value = "10000", message = "Up to 10000") BigDecimal deliveryOutsideDhaka,
            @NotNull(message = "Enter a percentage") @DecimalMin(value = "0", message = "Cannot be negative") @DecimalMax(value = "20", message = "Up to 20") BigDecimal onlineChargePercent,
            @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String bkashNumber,
            @Pattern(regexp = PHONE, message = PHONE_MESSAGE) String nagadNumber) {
    }

    public record VariantData(
            @Size(max = 40, message = "Colour can have up to 40 characters") String colour,
            @Size(max = 20, message = "Size can have up to 20 characters") String size,
            @NotNull(message = "Enter the stock") @DecimalMin(value = "0", message = "Stock cannot be negative")
            @Digits(integer = 6, fraction = 2, message = "Stock can have up to 6 digits and 2 decimals") BigDecimal stock) {
    }

    public record ProductData(
            @NotBlank(message = "Enter a name") @Size(max = 150, message = "Up to 150 characters") String name,
            @NotBlank(message = "Enter a description") @Size(max = 2000, message = "Up to 2000 characters") String description,
            @NotNull(message = "Choose a category") Long categoryId,
            @NotNull(message = "Choose a type") Long subcategoryId,
            @NotNull(message = "Enter a price") @DecimalMin(value = "1", message = "Price must be at least 1")
            @Digits(integer = 7, fraction = 2, message = "Up to 7 digits and 2 decimals") BigDecimal price,
            @DecimalMin(value = "1", message = "Price must be at least 1")
            @Digits(integer = 7, fraction = 2, message = "Up to 7 digits and 2 decimals") BigDecimal discountPrice,
            boolean featured,
            List<@NotNull @DecimalMin(value = "0.25", message = "Lengths start at 0.25") @DecimalMax(value = "99", message = "Lengths go up to 99")
            @Digits(integer = 2, fraction = 2, message = "Lengths can have 2 decimals") BigDecimal> lengths,
            @NotEmpty(message = "Add at least one colour or size with stock") @Size(max = 200, message = "Up to 200 rows") List<@Valid @NotNull VariantData> variants,
            /** Images in the order to show them: the URL of an existing one, or new:0, new:1, ... for the uploaded files. */
            List<String> images,
            /** Pictures around the product for the 360 degree view, written in the same way. */
            List<String> spinImages) {
    }
}
