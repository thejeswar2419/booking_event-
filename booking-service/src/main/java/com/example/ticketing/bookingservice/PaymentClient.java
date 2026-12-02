package com.example.ticketing.bookingservice;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
@FeignClient(name="payment-service")
public interface PaymentClient {
 record Charge(String bookingId,BigDecimal amount,boolean simulateFailure){}
 record Receipt(String bookingId,BigDecimal amount,String status){}
 @PostMapping("/api/payments/{id}/refund") Receipt refund(@PathVariable("id") String id);
 @PostMapping("/api/payments") Receipt charge(@RequestBody Charge request);
}
