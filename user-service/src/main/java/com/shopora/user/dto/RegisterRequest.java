package com.shopora.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Name is required") @Size(min = 2, max = 120) String name,
    @NotBlank @Email(message = "Enter a valid email") String email,
    @NotBlank
    @Size(min = 8, max = 12, message = "Password must be 8-12 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).+$",
        message = "Password must include an uppercase letter, lowercase letter, and number")
        String password) {}
