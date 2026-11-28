package com.recruitment.authservice.dto;

// role must be "CANDIDATE" or "RECRUITER"
public record RegisterRequest(String username, String password, String role, String email) {

    public RegisterRequest(String username, String password, String role) {
        this(username, password, role, null);
    }
}
