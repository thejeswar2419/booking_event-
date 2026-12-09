package com.example.ticketing.bookingservice;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id
    public String id;
    public Long eventId;
    public String username;
    public String customer;
    public int quantity;
    @Column(precision = 14, scale = 2)
    public BigDecimal total;
    public String status;
    public boolean simulateFailure;
    public Instant createdAt;

    protected Booking() {}
}
