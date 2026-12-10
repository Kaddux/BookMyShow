package com.pm.bookmyshow.repository;

import com.pm.bookmyshow.DTO.EventResponseDTO;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event,Long> {

    Event findEventById(Long id);


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id")
    Event findEventByIdForUpdate(@Param("id") Long id);

    Page<Event> findAll(Pageable pageable);

    List<Event> findByOrganizer(User organizer);

    void deleteEventByIdIs(Long id);

    @Query("""
    SELECT e
    FROM Event e
    LEFT JOIN e.registrations r ON r.status = :status
    GROUP BY e
    ORDER BY COUNT(r) DESC, e.id ASC
""")
    List<Event> findTrendingEvents(RegistrationStatus status, Pageable pageable);
}

