package com.example.ticketing.bookingservice;
import org.springframework.data.jpa.repository.JpaRepository;
public interface BookingRepository extends JpaRepository<Booking,String>{}
