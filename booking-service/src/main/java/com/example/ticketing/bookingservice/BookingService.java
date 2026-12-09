package com.example.ticketing.bookingservice;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import feign.FeignException;
import java.util.UUID;
import java.util.List;
@Service
public class BookingService {
 private final BookingRepository repo; private final EventClient events; private final PaymentClient payments;
 public BookingService(BookingRepository repo,EventClient events,PaymentClient payments){this.repo=repo;this.events=events;this.payments=payments;}
 public List<Booking> all(){return repo.findAll();}
 public List<Booking> forUser(String username){return repo.findByUsername(username);}
 public Booking get(String id){return repo.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Booking not found"));}
 public Booking create(Long eventId,String customer,int quantity,boolean fail){return create(eventId,customer,customer,quantity,fail);}
 public Booking create(Long eventId,String username,String customer,int quantity,boolean fail){Booking b=new Booking();b.id=UUID.randomUUID().toString();b.eventId=eventId;b.username=username;b.customer=(customer==null||customer.isBlank())?username:customer.trim();b.quantity=quantity;b.simulateFailure=fail;b.status="PENDING_RESERVATION";b.createdAt=java.time.Instant.now();repo.saveAndFlush(b);return retry(b.id);}
 // Confirmed bookings can be cancelled. Persist each step so retries are safe.
 public synchronized Booking cancel(String id){
  Booking b=get(id);
  if("CANCELLED".equals(b.status))return b;
  if("CONFIRMED".equals(b.status)){b.status="PENDING_REFUND";repo.saveAndFlush(b);}
  else if(!"PENDING_REFUND".equals(b.status)&&!"PENDING_CANCEL_RELEASE".equals(b.status))
   throw new ResponseStatusException(HttpStatus.CONFLICT,"Only confirmed bookings can be cancelled");
  return retry(id);
 }
 // Serialize orchestration in this single-instance demo. Each save commits locally before the next HTTP call.
 public synchronized Booking retry(String id){
  Booking b=get(id);
  if(b.status.equals("PENDING_RESERVATION")){
   try{var hold=events.reserve(b.eventId,new EventClient.ReserveRequest(b.id,b.quantity));b.total=hold.total();b.status="PENDING_PAYMENT";repo.saveAndFlush(b);}
   catch(FeignException e){if(e.status()==404||e.status()==409){b.status="REJECTED";repo.saveAndFlush(b);}return b;}
  }
  if(b.status.equals("PENDING_PAYMENT")){
   try{var receipt=payments.charge(new PaymentClient.Charge(b.id,b.total,b.simulateFailure));b.status=receipt.status().equals("SUCCESS")?"CONFIRMED":"PENDING_RELEASE";repo.saveAndFlush(b);}
   catch(FeignException e){return b;} // Unknown outcome: retry same payment ID, never release on timeout.
  }
  if(b.status.equals("PENDING_RELEASE")){
   try{events.release(b.eventId,b.id);b.status="PAYMENT_FAILED";repo.saveAndFlush(b);}
   catch(FeignException e){return b;}
  }
  if(b.status.equals("PENDING_REFUND")){
   try{var receipt=payments.refund(b.id);if(!"REFUNDED".equals(receipt.status()))return b;
    b.status="PENDING_CANCEL_RELEASE";repo.saveAndFlush(b);}
   catch(FeignException e){return b;}
  }
  if(b.status.equals("PENDING_CANCEL_RELEASE")){
   try{events.release(b.eventId,b.id);b.status="CANCELLED";repo.saveAndFlush(b);}
   catch(FeignException e){return b;}
  }
  return b;
 }
}
