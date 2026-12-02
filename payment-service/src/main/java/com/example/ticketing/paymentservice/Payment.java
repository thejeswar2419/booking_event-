package com.example.ticketing.paymentservice;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="payments")
public class Payment {
 @Id public String bookingId;
 @Column(precision=14,scale=2) public BigDecimal amount;
 public String status;
 protected Payment(){}
}
