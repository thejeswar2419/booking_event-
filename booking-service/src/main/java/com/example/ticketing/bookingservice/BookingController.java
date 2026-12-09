package com.example.ticketing.bookingservice;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {
    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    public record CreateBooking(
            @NotNull @Positive Long eventId,
            String customer,
            @Min(1) @Max(20) int quantity,
            boolean simulateFailure) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Booking create(
            @RequestHeader(value = "X-User-Name", required = false) String username,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @Valid @RequestBody CreateBooking r) {
        requireAuth(username, role);
        return service.create(r.eventId(), username, r.customer(), r.quantity(), r.simulateFailure());
    }

    @GetMapping
    public List<Booking> all(
            @RequestHeader(value = "X-User-Name", required = false) String username,
            @RequestHeader(value = "X-User-Role", required = false) String role) {
        requireAuth(username, role);
        if ("ADMIN".equals(role)) {
            return service.all();
        }
        return service.forUser(username);
    }

    @GetMapping("/{id}")
    public Booking get(
            @RequestHeader(value = "X-User-Name", required = false) String username,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable String id) {
        requireAuth(username, role);
        Booking b = service.get(id);
        requireOwnerOrAdmin(b, username, role);
        return b;
    }

    @PostMapping("/{id}/cancel")
    public Booking cancel(
            @RequestHeader(value = "X-User-Name", required = false) String username,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable String id) {
        requireAuth(username, role);
        Booking b = service.get(id);
        requireOwnerOrAdmin(b, username, role);
        return service.cancel(id);
    }

    @PostMapping("/{id}/retry")
    public Booking retry(
            @RequestHeader(value = "X-User-Name", required = false) String username,
            @RequestHeader(value = "X-User-Role", required = false) String role,
            @PathVariable String id) {
        requireAuth(username, role);
        Booking b = service.get(id);
        requireOwnerOrAdmin(b, username, role);
        return service.retry(id);
    }

    private void requireAuth(String username, String role) {
        if (username == null || username.isBlank() || role == null || role.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
    }

    private void requireOwnerOrAdmin(Booking b, String username, String role) {
        if ("ADMIN".equals(role)) {
            return;
        }
        if (b.username == null || !b.username.equalsIgnoreCase(username)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only access your own bookings");
        }
    }
}
