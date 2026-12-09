package com.example.ticketing.eventservice;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService service;
    private final String internalToken;

    public EventController(
            EventService service,
            @Value("${internal.service-token:eventdesk-internal-service-secret-2026}") String internalToken) {
        this.service = service;
        this.internalToken = internalToken;
    }

    public record CreateEvent(
            @NotBlank String name,
            @NotBlank String venue,
            @NotNull @Future LocalDateTime startsAt,
            @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
            @Min(1) @Max(1000000) int capacity) {}

    public record Reserve(@NotBlank String bookingId, @Min(1) @Max(20) int quantity) {}

    @GetMapping
    public List<Event> all() {
        return service.all();
    }

    @GetMapping("/{id}")
    public Event get(@PathVariable Long id) {
        return service.get(id);
    }

    @GetMapping("/reservations")
    public List<Reservation> allReservations(@RequestHeader(value = "X-User-Role", required = false) String role) {
        requireAdmin(role);
        return service.allReservations();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Event create(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Valid @RequestBody CreateEvent r) {
        requireAdmin(role);
        return service.create(r.name(), r.venue(), r.startsAt(), r.price(), r.capacity());
    }

    @PutMapping("/{id}")
    public Event update(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable Long id,
            @Valid @RequestBody CreateEvent r) {
        requireAdmin(role);
        return service.update(id, r.name(), r.venue(), r.startsAt(), r.price(), r.capacity());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable Long id) {
        requireAdmin(role);
        service.delete(id);
    }

    @PostMapping("/{id}/reservations")
    public Reservation reserve(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Internal-Token", required = false) String token,
            @PathVariable Long id,
            @Valid @RequestBody Reserve r) {
        requireInternalOrAdmin(role, token);
        return service.reserve(id, r.bookingId(), r.quantity());
    }

    @DeleteMapping("/{id}/reservations/{bookingId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @RequestHeader(value = "X-Internal-Token", required = false) String token,
            @PathVariable Long id,
            @PathVariable String bookingId) {
        requireInternalOrAdmin(role, token);
        service.release(id, bookingId);
    }

    private void requireAdmin(String role) {
        if (role == null || role.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (!"ADMIN".equals(role)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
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
