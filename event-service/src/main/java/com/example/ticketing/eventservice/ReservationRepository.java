package com.example.ticketing.eventservice;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReservationRepository extends JpaRepository<Reservation, String> {
    void deleteByEventId(Long eventId);
}
