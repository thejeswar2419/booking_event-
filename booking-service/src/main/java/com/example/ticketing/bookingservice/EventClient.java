package com.example.ticketing.bookingservice;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
@FeignClient(name="event-service")
public interface EventClient {
 record ReserveRequest(String bookingId,int quantity){}
 record Hold(String bookingId,Long eventId,int quantity,BigDecimal total,String status){}
 @PostMapping("/api/events/{id}/reservations") Hold reserve(@PathVariable("id") Long id,@RequestBody ReserveRequest request);
 @DeleteMapping("/api/events/{id}/reservations/{bookingId}") void release(@PathVariable("id") Long id,@PathVariable("bookingId") String bookingId);
}
