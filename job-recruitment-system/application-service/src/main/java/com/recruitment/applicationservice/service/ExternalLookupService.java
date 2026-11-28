package com.recruitment.applicationservice.service;

import com.recruitment.applicationservice.dto.JobSummaryDto;
import com.recruitment.applicationservice.dto.UserSummaryDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Service
public class ExternalLookupService {

    private static final Logger log = LoggerFactory.getLogger(ExternalLookupService.class);

    private final RestTemplate restTemplate;

    public ExternalLookupService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public Optional<UserSummaryDto> findCandidateUser(Long candidateId, String fallbackCandidateUsername) {
        if (candidateId != null) {
            try {
                UserSummaryDto user = restTemplate.getForObject(
                        "http://auth-service/api/internal/users/{id}",
                        UserSummaryDto.class,
                        candidateId);
                if (user != null && "CANDIDATE".equalsIgnoreCase(user.role())) {
                    return Optional.of(user);
                }
                if (user != null) {
                    log.warn("User id {} has role '{}' rather than CANDIDATE; ignoring for candidate email.",
                            candidateId, user.role());
                }
            } catch (RestClientException ex) {
                log.warn("Could not retrieve candidate id {} from auth-service: {}", candidateId, ex.getMessage());
            }
        }

        if (fallbackCandidateUsername != null && !fallbackCandidateUsername.isBlank()) {
            try {
                UserSummaryDto user = restTemplate.getForObject(
                        "http://auth-service/api/internal/users/by-username/{username}",
                        UserSummaryDto.class,
                        fallbackCandidateUsername);
                if (user != null && "CANDIDATE".equalsIgnoreCase(user.role())) {
                    return Optional.of(user);
                }
            } catch (RestClientException ex) {
                log.warn("Could not retrieve candidate '{}' from auth-service: {}",
                        fallbackCandidateUsername, ex.getMessage());
            }
        }

        return Optional.empty();
    }

    public Optional<JobSummaryDto> findJob(Long jobId) {
        if (jobId == null) {
            return Optional.empty();
        }
        try {
            JobSummaryDto job = restTemplate.getForObject(
                    "http://job-service/api/jobs/{jobId}",
                    JobSummaryDto.class,
                    jobId);
            return Optional.ofNullable(job);
        } catch (RestClientException ex) {
            log.warn("Could not retrieve job {} from job-service: {}", jobId, ex.getMessage());
            return Optional.empty();
        }
    }
}
