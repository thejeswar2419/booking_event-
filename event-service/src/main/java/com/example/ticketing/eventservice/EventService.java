package com.example.ticketing.eventservice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
@Service
public class EventService {
 private final EventRepository events; private final ReservationRepository reservations;
 public EventService(EventRepository events,ReservationRepository reservations){this.events=events;this.reservations=reservations;}
 public List<Event> all(){return events.findAll();}
 public List<Reservation> allReservations(){return reservations.findAll();}
 public Event get(Long id){return events.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));}
 public Event create(String name,String venue,LocalDateTime startsAt,BigDecimal price,int capacity){Event e=new Event();e.name=name;e.venue=venue;e.startsAt=startsAt;e.price=price;e.capacity=capacity;e.available=capacity;return events.save(e);}
 // Preserve occupied seats when changing total capacity. Use the same lock as reserve/release.
 @Transactional public Event update(Long id,String name,String venue,LocalDateTime startsAt,BigDecimal price,int capacity){
  Event e=events.lock(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));
  int occupied=e.capacity-e.available;
  if(capacity<occupied)throw new ResponseStatusException(HttpStatus.CONFLICT,"Capacity cannot be below reserved tickets: "+occupied);
  e.name=name;e.venue=venue;e.startsAt=startsAt;e.price=price;e.capacity=capacity;e.available=capacity-occupied;
  return e;
 }
 @Transactional public void delete(Long id){
  Event e=events.lock(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));
  reservations.deleteByEventId(id);
  events.delete(e);
 }
 @Transactional public Reservation reserve(Long eventId,String bookingId,int quantity){
  Event e=events.lock(eventId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));
  Reservation old=reservations.findById(bookingId).orElse(null);
  if(old!=null){if(!old.eventId.equals(eventId)||old.quantity!=quantity||!old.status.equals("HELD"))throw new ResponseStatusException(HttpStatus.CONFLICT,"Reservation conflict");return old;}
  if(e.startsAt.isBefore(LocalDateTime.now())||e.available<quantity)throw new ResponseStatusException(HttpStatus.CONFLICT,"Event ended or insufficient tickets");
  e.available-=quantity; Reservation r=new Reservation();r.bookingId=bookingId;r.eventId=eventId;r.quantity=quantity;r.total=e.price.multiply(BigDecimal.valueOf(quantity));r.status="HELD";return reservations.save(r);
 }
 @Transactional public void release(Long eventId,String bookingId){
  Event e=events.lock(eventId).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Event not found"));
  Reservation r=reservations.findById(bookingId).orElse(null);
  if(r==null)return;
  if(!r.eventId.equals(eventId))throw new ResponseStatusException(HttpStatus.CONFLICT,"Wrong event");
  if(r.status.equals("HELD")){e.available+=r.quantity;r.status="RELEASED";}
 }
}
