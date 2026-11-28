package com.recruitment.recruitmentservice.service;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

/**
 * Propagates final REJECTED status updates to application-service so application
 * status stays consistent and application-service sends a single rejection email.
 */
@Service
public class ApplicationStatusSyncClient {

    private static final Logger log = LoggerFactory.getLogger(ApplicationStatusSyncClient.class);

    private final RestTemplate restTemplate;

    public ApplicationStatusSyncClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void markApplicationRejected(Long applicationId) {
        if (applicationId == null) {
            return;
        }
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            String authHeader = resolveAuthorizationHeader();
            if (authHeader != null && !authHeader.isBlank()) {
                headers.set(HttpHeaders.AUTHORIZATION, authHeader);
            }

            HttpEntity<Map<String, String>> entity = new HttpEntity<>(Map.of("status", "REJECTED"), headers);
            restTemplate.exchange(
                    "http://application-service/api/applications/{applicationId}/status",
                    HttpMethod.PATCH,
                    entity,
                    Void.class,
                    applicationId);
            log.info("Synced REJECTED status to application-service for application {}.", applicationId);
        } catch (RestClientException ex) {
            log.error("Failed to sync REJECTED status to application-service for application {}: {}",
                    applicationId, ex.getMessage());
        }
    }

    private String resolveAuthorizationHeader() {
        var attrs = RequestContextHolder.getRequestAttributes();
        if (attrs instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest request = servletAttrs.getRequest();
            return request.getHeader(HttpHeaders.AUTHORIZATION);
        }
        return null;
    }
}
