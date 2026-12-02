package com.example.ticketing.bookingservice;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
@RestController @RequestMapping("/api/bookings")
public class BookingController {
 private final BookingService service;
 public BookingController(BookingService service){this.service=service;}
 public record CreateBooking(@NotNull @Positive Long eventId,@NotBlank String customer,@Min(1) @Max(20) int quantity,boolean simulateFailure){}
 @PostMapping @ResponseStatus(org.springframework.http.HttpStatus.CREATED) public Booking create(@Valid @RequestBody CreateBooking r){return service.create(r.eventId(),r.customer(),r.quantity(),r.simulateFailure());}
 @GetMapping public List<Booking> all(){return service.all();}
 @GetMapping("/{id}") public Booking get(@PathVariable String id){return service.get(id);}
 @PostMapping("/{id}/cancel") public Booking cancel(@PathVariable String id){return service.cancel(id);}
 @PostMapping("/{id}/retry") public Booking retry(@PathVariable String id){return service.retry(id);}
}
