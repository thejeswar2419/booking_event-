package com.example.ticketing.eventservice;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
@RestController @RequestMapping("/api/events")
public class EventController {
 private final EventService service;
 public EventController(EventService service){this.service=service;}
 public record CreateEvent(@NotBlank String name,@NotBlank String venue,@NotNull @Future LocalDateTime startsAt,@NotNull @DecimalMin("0.01") @Digits(integer=10,fraction=2) BigDecimal price,@Min(1) @Max(1000000) int capacity){}
 public record Reserve(@NotBlank String bookingId,@Min(1) @Max(20) int quantity){}
 @GetMapping public List<Event> all(){return service.all();}
 @GetMapping("/{id}") public Event get(@PathVariable Long id){return service.get(id);}
 @PostMapping @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Event create(@Valid @RequestBody CreateEvent r){return service.create(r.name(),r.venue(),r.startsAt(),r.price(),r.capacity());}
 @PutMapping("/{id}") public Event update(@PathVariable Long id,@Valid @RequestBody CreateEvent r){return service.update(id,r.name(),r.venue(),r.startsAt(),r.price(),r.capacity());}
 @PostMapping("/{id}/reservations") public Reservation reserve(@PathVariable Long id,@Valid @RequestBody Reserve r){return service.reserve(id,r.bookingId(),r.quantity());}
 @DeleteMapping("/{id}/reservations/{bookingId}") @ResponseStatus(org.springframework.http.HttpStatus.NO_CONTENT) public void release(@PathVariable Long id,@PathVariable String bookingId){service.release(id,bookingId);}
}
