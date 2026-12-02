package com.example.ticketing.paymentservice;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/payments")
public class PaymentController {
 private final PaymentService service;
 public PaymentController(PaymentService service){this.service=service;}
 public record Charge(@NotBlank String bookingId,@NotNull @DecimalMin("0.01") @Digits(integer=12,fraction=2) BigDecimal amount,boolean simulateFailure){}
 @PostMapping public Payment charge(@Valid @RequestBody Charge r){return service.charge(r.bookingId(),r.amount(),r.simulateFailure());}
 @PostMapping("/{id}/refund") public Payment refund(@PathVariable String id){return service.refund(id);}
 @GetMapping("/{id}") public Payment get(@PathVariable String id){return service.get(id);}
}
