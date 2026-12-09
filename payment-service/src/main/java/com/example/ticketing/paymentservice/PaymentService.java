package com.example.ticketing.paymentservice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.util.List;
@Service
public class PaymentService {
 private final PaymentRepository repo;
 public PaymentService(PaymentRepository repo){this.repo=repo;}
 public List<Payment> all(){return repo.findAll();}
 // One service instance for the learning project; serialize duplicate payment attempts.
 public synchronized Payment charge(String bookingId,BigDecimal amount,boolean simulateFailure){return persist(bookingId,amount,simulateFailure);}
 private Payment persist(String bookingId,BigDecimal amount,boolean fail){
  Payment old=repo.findById(bookingId).orElse(null);
  if(old!=null){if(old.amount.compareTo(amount)!=0)throw new ResponseStatusException(HttpStatus.CONFLICT,"Amount mismatch");return old;}
  Payment p=new Payment();p.bookingId=bookingId;p.amount=amount;p.status=fail?"FAILED":"SUCCESS";return repo.saveAndFlush(p);
 }
 // Simulated refund, idempotent for repeated requests.
 public synchronized Payment refund(String id){
  Payment p=get(id);
  if("REFUNDED".equals(p.status))return p;
  if(!"SUCCESS".equals(p.status))throw new ResponseStatusException(HttpStatus.CONFLICT,"Only successful payments can be refunded");
  p.status="REFUNDED";return repo.saveAndFlush(p);
 }
 public Payment get(String id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Payment not found"));}
}
