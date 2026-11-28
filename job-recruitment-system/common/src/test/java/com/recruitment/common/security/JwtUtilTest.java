package com.recruitment.common.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    private JwtUtil jwtUtil;
    private static final String SECRET = "kl-university-24sdcs03a-soa-review1-job-recruitment-secret-key-2026";
    private static final long EXPIRATION_MS = 60000;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, EXPIRATION_MS);
    }

    @Test
    void generateTokenAndExtractClaims() {
        String token = jwtUtil.generateToken("testuser", "RECRUITER");
        assertNotNull(token);

        assertEquals("testuser", jwtUtil.extractUsername(token));
        assertEquals("RECRUITER", jwtUtil.extractRole(token));
        assertTrue(jwtUtil.isTokenValid(token));
    }

    @Test
    void invalidTokenReturnsFalse() {
        assertFalse(jwtUtil.isTokenValid("invalid.jwt.token"));
    }

    @Test
    void expiredTokenValidation() {
        JwtUtil expiredJwtUtil = new JwtUtil(SECRET, -1000);
        String token = expiredJwtUtil.generateToken("expiredUser", "CANDIDATE");
        assertFalse(jwtUtil.isTokenValid(token));
    }
}
