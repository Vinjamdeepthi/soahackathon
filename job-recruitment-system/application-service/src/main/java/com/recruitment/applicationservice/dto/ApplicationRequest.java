package com.recruitment.applicationservice.dto;

// Simple request DTO for the Review 1 API design. Validation annotations can be
// added once field-level rules are finalized in Review 2.
public record ApplicationRequest(Long jobId, Long candidateId, String resumeLink) {
}
