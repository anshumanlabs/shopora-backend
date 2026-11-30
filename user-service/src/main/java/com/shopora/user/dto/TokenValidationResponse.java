package com.shopora.user.dto;

public record TokenValidationResponse(boolean valid, String userId, String email, String role) {}
