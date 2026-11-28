package com.recruitment.apigateway.filter;

import com.recruitment.common.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthenticationFilterTest {

    private JwtAuthenticationFilter filter;
    private JwtUtil jwtUtil;
    private static final String SECRET = "kl-university-24sdcs03a-soa-review1-job-recruitment-secret-key-2026";

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil(SECRET, 60000);
        filter = new JwtAuthenticationFilter(jwtUtil);
    }

    @Test
    void publicAuthEndpointPassesThrough() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/auth/login").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);

        GatewayFilterChain chain = ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertTrue(filterChainExecuted.get());
    }

    @Test
    void missingTokenReturnsUnauthorized() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/jobs").build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);

        GatewayFilterChain chain = ex -> {
            filterChainExecuted.set(true);
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertFalse(filterChainExecuted.get());
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void validTokenAddsHeadersAndPassesThrough() {
        String token = jwtUtil.generateToken("candidate1", "CANDIDATE");
        MockServerHttpRequest request = MockServerHttpRequest.get("/api/jobs")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        AtomicBoolean filterChainExecuted = new AtomicBoolean(false);

        GatewayFilterChain chain = ex -> {
            filterChainExecuted.set(true);
            assertEquals("candidate1", ex.getRequest().getHeaders().getFirst("X-Auth-Username"));
            assertEquals("CANDIDATE", ex.getRequest().getHeaders().getFirst("X-Auth-Role"));
            return Mono.empty();
        };

        filter.filter(exchange, chain).block();
        assertTrue(filterChainExecuted.get());
    }
}
