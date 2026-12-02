package com.example.ticketing.eventservice;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;
public interface EventRepository extends JpaRepository<Event,Long> {
 @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select e from Event e where e.id=:id") Optional<Event> lock(@Param("id") Long id);
}
