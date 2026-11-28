package com.recruitment.authservice.dto;

public record AuthResponse(String token, String username, String role, Long userId) {

    public AuthResponse(String token, String username, String role) {
        this(token, username, role, null);
    }
}
