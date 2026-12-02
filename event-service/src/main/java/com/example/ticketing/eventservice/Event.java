package com.example.ticketing.eventservice;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
@Entity @Table(name="events")
public class Event {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
 public String name; public String venue; public LocalDateTime startsAt;
 @Column(precision=12,scale=2) public BigDecimal price;
 public int capacity; public int available;
 protected Event() {}
}
