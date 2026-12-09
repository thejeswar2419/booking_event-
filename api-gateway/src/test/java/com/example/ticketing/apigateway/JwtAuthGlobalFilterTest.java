package com.example.ticketing.apigateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class JwtAuthGlobalFilterTest {
    private static final String SECRET = "eventdesk-super-secret-jwt-key-2026-must-be-at-least-32-bytes";
    private final JwtAuthGlobalFilter filter = new JwtAuthGlobalFilter(SECRET);

    private String tokenFor(String username, String role) {
        return Jwts.builder()
                .subject(username)
                .claim("userId", 1L)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60000))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Test
    void publicEventsListAllowedWithoutToken() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/events").build());
        var passed = new AtomicReference<>(false);
        GatewayFilterChain chain = ex -> {
            passed.set(true);
            return Mono.empty();
        };
        filter.filter(exchange, chain).block();
        assertTrue(passed.get());
    }

    @Test
    void bookingsRejectedWithoutToken() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/bookings").build());
        filter.filter(exchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    void userCannotCreateEvent() {
        var req = MockServerHttpRequest.post("/api/events")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor("alice", "USER"))
                .build();
        var exchange = MockServerWebExchange.from(req);
        filter.filter(exchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    void userCannotDeleteEvent() {
        var req = MockServerHttpRequest.delete("/api/events/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor("alice", "USER"))
                .build();
        var exchange = MockServerWebExchange.from(req);
        filter.filter(exchange, ex -> Mono.empty()).block();
        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    void adminCanCreateEventAndHeadersAreInjected() {
        var req = MockServerHttpRequest.post("/api/events")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenFor("admin", "ADMIN"))
                .header("X-User-Role", "SPOOFED")
                .build();
        var exchange = MockServerWebExchange.from(req);
        var forwardedRole = new AtomicReference<String>();
        var forwardedUser = new AtomicReference<String>();
        GatewayFilterChain chain = ex -> {
            forwardedRole.set(ex.getRequest().getHeaders().getFirst("X-User-Role"));
            forwardedUser.set(ex.getRequest().getHeaders().getFirst("X-User-Name"));
            return Mono.empty();
        };
        filter.filter(exchange, chain).block();
        assertEquals("ADMIN", forwardedRole.get());
        assertEquals("admin", forwardedUser.get());
    }
}
