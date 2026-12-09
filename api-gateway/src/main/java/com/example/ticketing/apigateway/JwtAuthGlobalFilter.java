package com.example.ticketing.apigateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {
    private final SecretKey key;

    public JwtAuthGlobalFilter(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public int getOrder() {
        return -100;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        HttpMethod method = exchange.getRequest().getMethod();

        if (!path.startsWith("/api/")) {
            return chain.filter(exchange);
        }

        if (isPublicApi(path, method)) {
            return chain.filter(exchange);
        }

        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return errorResponse(exchange, HttpStatus.UNAUTHORIZED, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7).trim();
        Claims claims;
        try {
            claims = Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();
        } catch (JwtException | IllegalArgumentException ex) {
            return errorResponse(exchange, HttpStatus.UNAUTHORIZED, "Invalid or expired JWT token");
        }

        String username = claims.getSubject();
        String role = claims.get("role", String.class);
        Object userIdObj = claims.get("userId");
        String userId = userIdObj != null ? String.valueOf(userIdObj) : "";

        if (username == null || username.isBlank() || role == null || role.isBlank()) {
            return errorResponse(exchange, HttpStatus.UNAUTHORIZED, "Invalid JWT claims");
        }

        if (requiresAdmin(path, method) && !"ADMIN".equals(role)) {
            return errorResponse(exchange, HttpStatus.FORBIDDEN, "Admin access required");
        }

        ServerHttpRequest mutated = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove("X-User-Name");
                    headers.remove("X-User-Role");
                    headers.remove("X-User-Id");
                    headers.add("X-User-Name", username);
                    headers.add("X-User-Role", role);
                    headers.add("X-User-Id", userId);
                })
                .build();

        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private boolean isPublicApi(String path, HttpMethod method) {
        if (HttpMethod.POST.equals(method) && ("/api/auth/login".equals(path) || "/api/auth/register".equals(path))) {
            return true;
        }
        if (HttpMethod.GET.equals(method)) {
            if ("/api/events".equals(path)) {
                return true;
            }
            if (path.startsWith("/api/events/") && !path.equals("/api/events/reservations")) {
                String rest = path.substring("/api/events/".length());
                return !rest.isEmpty() && !rest.contains("/");
            }
        }
        return false;
    }

    private boolean requiresAdmin(String path, HttpMethod method) {
        if (path.equals("/api/auth/users")) {
            return true;
        }
        if (path.equals("/api/events/reservations")) {
            return true;
        }
        if (path.startsWith("/api/events") && (HttpMethod.POST.equals(method) || HttpMethod.PUT.equals(method) || HttpMethod.DELETE.equals(method))) {
            return true;
        }
        if (path.equals("/api/payments") && HttpMethod.GET.equals(method)) {
            return true;
        }
        if (path.startsWith("/api/payments") && HttpMethod.POST.equals(method)) {
            return true;
        }
        return false;
    }

    private Mono<Void> errorResponse(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"status\":" + status.value() + ",\"error\":\"" + status.getReasonPhrase() + "\",\"message\":\"" + escapeJson(message) + "\"}";
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }

    private String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
