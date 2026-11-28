package com.recruitment.jobservice.dto;

// Simple request DTO for the Review 1 API design. Validation annotations can be
// added once field-level rules are finalized in Review 2.
public record JobRequest(String companyName, String role, String location, String status) {
}
