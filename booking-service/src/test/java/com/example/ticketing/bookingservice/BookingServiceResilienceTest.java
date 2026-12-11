package com.example.ticketing.bookingservice;

import feign.Request;
import feign.RetryableException;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookingServiceResilienceTest {
    @Test
    void transientReservationFailureLeavesBookingPending() {
        var repo = mock(BookingRepository.class);
        var event = mock(EventClient.class);
        var payment = mock(PaymentClient.class);
        Booking booking = new Booking();
        booking.id = "b4";
        booking.eventId = 1L;
        booking.quantity = 2;
        booking.status = "PENDING_RESERVATION";

        when(repo.findById("b4")).thenReturn(Optional.of(booking));
        var request = Request.create(
                Request.HttpMethod.POST,
                "http://event-service/api/events/1/reservations",
                Map.of(),
                null,
                StandardCharsets.UTF_8);
        when(event.reserve(eq(1L), any())).thenThrow(
                new RetryableException(503, "Unavailable", Request.HttpMethod.POST, null, (Long) null, request));

        assertEquals("PENDING_RESERVATION", new BookingService(repo, event, payment).retry("b4").status);
        verify(event, times(3)).reserve(eq(1L), any());
    }
}
