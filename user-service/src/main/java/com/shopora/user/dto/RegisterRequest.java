package com.shopora.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
    @NotBlank(message = "Name is required") @Size(min = 2, max = 120) String name,
    @NotBlank @Email(message = "Enter a valid email") String email,
    @NotBlank @Size(min = 10, max = 72, message = "Password must be 10-72 characters")
        String password) {}
