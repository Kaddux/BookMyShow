package com.pm.bookmyshow.repository;

import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.model.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration,Long> {


    Page<Registration> getRegistrationByUser(User user, Pageable pageable);

    Page<Registration> getRegistrationByUserAndStatus(User user, RegistrationStatus status, Pageable pageable);
    void deleteByUser(User user);

    Registration findRegistrationByUserAndEvent(User user, Event event);

    Integer countRegistrationByEventAndStatus(Event event, RegistrationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Registration findRegistrationByIdAndEventId(Long id, Long eventId);

    List<Registration> findByUserAndEventOrderByRegisteredAtAsc(User user, Event event);
}
