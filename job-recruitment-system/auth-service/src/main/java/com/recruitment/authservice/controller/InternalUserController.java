package com.recruitment.authservice.controller;

import com.recruitment.authservice.dto.UserSummaryResponse;
import com.recruitment.authservice.entity.AppUser;
import com.recruitment.authservice.repository.AppUserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal user lookup endpoints for service-to-service communication (not routed by API Gateway).
 * Returns safe user metadata without password hashes.
 */
@RestController
@RequestMapping("/api/internal/users")
public class InternalUserController {

    private final AppUserRepository userRepository;

    public InternalUserController(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserSummaryResponse> getById(@PathVariable("id") Long id) {
        return userRepository.findById(id)
                .map(this::toSummary)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/by-username/{username}")
    public ResponseEntity<UserSummaryResponse> getByUsername(@PathVariable("username") String username) {
        return userRepository.findByUsername(username)
                .map(this::toSummary)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    private UserSummaryResponse toSummary(AppUser user) {
        return new UserSummaryResponse(user.getId(), user.getUsername(), user.getRole(), user.getEmail());
    }
}
