package com.example.ticketing.eventservice;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="reservations")
public class Reservation {
 @Id public String bookingId;
 public Long eventId; public int quantity;
 @Column(precision=14,scale=2) public BigDecimal total;
 public String status;
 protected Reservation() {}
}
