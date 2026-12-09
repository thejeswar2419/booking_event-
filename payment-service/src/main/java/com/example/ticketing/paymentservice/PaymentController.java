package com.example.ticketing.paymentservice;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {
    private final PaymentService service;
    private final String internalToken;

    public PaymentController(
            PaymentService service,
            @Value("${internal.service-token:eventdesk-internal-service-secret-2026}") String internalToken) {
        this.service = service;
        this.internalToken = internalToken;
    }

    public record Charge(
            @NotBlank String bookingId,
            @NotNull @DecimalMin("0.01") @Digits(integer = 12, fraction = 2) BigDecimal amount,
            boolean simulateFailure) {}

    @GetMapping
    public List<Payment> all(@RequestHeader(value = "X-User-Role", required = false) String role) {
        if (role == null || role.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (!"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        return service.all();
    }

    @PostMapping
    public Payment charge(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Internal-Token", required = false) String token,
            @Valid @RequestBody Charge r) {
        requireInternalOrAdmin(role, token);
        return service.charge(r.bookingId(), r.amount(), r.simulateFailure());
    }

    @PostMapping("/{id}/refund")
    public Payment refund(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Internal-Token", required = false) String token,
            @PathVariable String id) {
        requireInternalOrAdmin(role, token);
        return service.refund(id);
    }

    @GetMapping("/{id}")
    public Payment get(
            @RequestHeader(value = "X-User-Name", required = false) String username,
            @PathVariable String id) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return service.get(id);
    }

    private void requireInternalOrAdmin(String role, String token) {
        if (internalToken.equals(token) || "ADMIN".equals(role)) {
            return;
        }
        if (role == null || role.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
    }
}
