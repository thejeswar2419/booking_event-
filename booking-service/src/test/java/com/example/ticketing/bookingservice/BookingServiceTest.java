package com.example.ticketing.bookingservice;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.Optional;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
class BookingServiceTest {
 @Test void failedPaymentReleasesTickets(){
  var repo=mock(BookingRepository.class);var event=mock(EventClient.class);var payment=mock(PaymentClient.class);
  Booking b=new Booking();b.id="b1";b.eventId=1L;b.quantity=2;b.status="PENDING_RESERVATION";b.simulateFailure=true;
  when(repo.findById("b1")).thenReturn(Optional.of(b));
  when(event.reserve(eq(1L),any())).thenReturn(new EventClient.Hold("b1",1L,2,new BigDecimal("998"),"HELD"));
  when(payment.charge(any())).thenReturn(new PaymentClient.Receipt("b1",new BigDecimal("998"),"FAILED"));
  assertEquals("PAYMENT_FAILED",new BookingService(repo,event,payment).retry("b1").status);
  verify(event).release(1L,"b1");
 }
 @Test void cancellationRefundsAndReleasesExactlyOnce(){
  var repo=mock(BookingRepository.class);var event=mock(EventClient.class);var payment=mock(PaymentClient.class);
  Booking b=new Booking();b.id="b3";b.eventId=1L;b.quantity=2;b.status="CONFIRMED";b.total=new BigDecimal("998");
  when(repo.findById("b3")).thenReturn(Optional.of(b));
  when(payment.refund("b3")).thenReturn(new PaymentClient.Receipt("b3",b.total,"REFUNDED"));
  var service=new BookingService(repo,event,payment);
  assertEquals("CANCELLED",service.cancel("b3").status);
  assertEquals("CANCELLED",service.cancel("b3").status);
  verify(payment,times(1)).refund("b3");verify(event,times(1)).release(1L,"b3");
 }
 @Test void successfulPaymentDoesNotRelease(){
  var repo=mock(BookingRepository.class);var event=mock(EventClient.class);var payment=mock(PaymentClient.class);
  Booking b=new Booking();b.id="b2";b.eventId=1L;b.quantity=2;b.status="PENDING_PAYMENT";b.total=new BigDecimal("998");
  when(repo.findById("b2")).thenReturn(Optional.of(b));
  when(payment.charge(any())).thenReturn(new PaymentClient.Receipt("b2",b.total,"SUCCESS"));
  assertEquals("CONFIRMED",new BookingService(repo,event,payment).retry("b2").status);verifyNoInteractions(event);
 }
}
