package com.pm.bookmyshow.repository;

import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event,Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Event findEventById(Long id);

    Page<Event> findAll(Pageable pageable);

    List<Event> findByOrganizer(User organizer);

    void deleteEventByIdIs(Long id);
}
