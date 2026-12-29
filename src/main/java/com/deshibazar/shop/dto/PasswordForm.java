package com.deshibazar.shop.dto;

import jakarta.validation.constraints.*;

public class PasswordForm {

    @NotEmpty(message = "Enter your current password")
    private String currentPassword;

    @NotNull(message = "Enter a new password")
    @Size(min = 8, max = 64, message = "Password must have 8 to 64 characters")
    private String newPassword;

    private String confirmPassword;

    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getConfirmPassword() { return confirmPassword; }
    public void setConfirmPassword(String confirmPassword) { this.confirmPassword = confirmPassword; }
}
