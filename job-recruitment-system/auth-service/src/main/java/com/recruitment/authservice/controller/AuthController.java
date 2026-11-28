package com.recruitment.authservice.controller;

import com.recruitment.authservice.dto.AuthResponse;
import com.recruitment.authservice.dto.LoginRequest;
import com.recruitment.authservice.dto.RegisterRequest;
import com.recruitment.authservice.entity.AppUser;
import com.recruitment.authservice.repository.AppUserRepository;
import com.recruitment.common.mail.EmailService;
import com.recruitment.common.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final Set<String> VALID_ROLES = Set.of("CANDIDATE", "RECRUITER");
    private static final Pattern BASIC_EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    public AuthController(AppUserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtUtil jwtUtil,
                          EmailService emailService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
        this.emailService = emailService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
        if (request.username() == null || request.username().isBlank()
                || request.password() == null || request.password().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "username and password are required"));
        }

        String role = request.role() == null ? "" : request.role().toUpperCase();
        if (!VALID_ROLES.contains(role)) {
            return ResponseEntity.badRequest().body(Map.of("error", "role must be CANDIDATE or RECRUITER"));
        }

        String normalizedEmail = normalizeEmail(request.email());
        if (normalizedEmail != null && !BASIC_EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            return ResponseEntity.badRequest().body(Map.of("error", "invalid email address"));
        }
        if (normalizedEmail == null && BASIC_EMAIL_PATTERN.matcher(request.username().trim()).matches()) {
            normalizedEmail = request.username().trim();
        }

        String username = request.username().trim();
        if (userRepository.findByUsername(username).isPresent()) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "username already exists"));
        }

        AppUser user = new AppUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(role);
        user.setEmail(normalizedEmail);
        AppUser saved = userRepository.save(user);

        if (saved.getEmail() != null) {
            String subject = "Welcome to Online Job Recruitment System";
            String body = "Hello " + saved.getUsername() + ",\n\n"
                    + "Your registration as " + saved.getRole() + " was successful.\n"
                    + "You can now log in and use the Online Job Recruitment System.\n\n"
                    + "Best regards,\nOnline Job Recruitment Team";
            emailService.sendEmail(saved.getEmail(), subject, body);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "registered");
        response.put("id", saved.getId());
        response.put("username", saved.getUsername());
        response.put("role", saved.getRole());
        if (saved.getEmail() != null) {
            response.put("email", saved.getEmail());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest request) {
        if (request.username() == null || request.password() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "invalid username or password"));
        }
        var userOpt = userRepository.findByUsername(request.username().trim());
        if (userOpt.isEmpty() || !passwordEncoder.matches(request.password(), userOpt.get().getPassword())) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "invalid username or password"));
        }
        AppUser user = userOpt.get();
        String token = jwtUtil.generateToken(user.getUsername(), user.getRole());
        return ResponseEntity.ok(new AuthResponse(token, user.getUsername(), user.getRole(), user.getId()));
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim();
    }
}
