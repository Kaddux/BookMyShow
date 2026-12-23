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
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RegistrationRepository extends JpaRepository<Registration,Long> {


    Page<Registration> getRegistrationByUserUserId(UUID userUserId, Pageable pageable);

    Registration findRegistrationById(Long id);

    Page<Registration> getRegistrationByUserUserIdAndStatus(UUID userUserId, RegistrationStatus status, Pageable pageable);
    void deleteByUser(User user);


    void deleteByEvent(Event event);

    Integer countRegistrationByEventAndStatus(Event event, RegistrationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Registration findRegistrationByIdAndEventId(Long id, Long eventId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Registration r where r.id = :id")
    Optional<Registration> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select r from Registration r
            join fetch r.event
            join fetch r.user
            where r.status = :pending and r.expiredAt < :now
            order by r.id
            """)
    List<Registration> findPendingExpiredBefore(
            @Param("pending") RegistrationStatus pending,
            @Param("now") LocalDateTime now);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("update Registration r set r.status = :expired " +
            "where r.id = :id and r.status = :pending and r.expiredAt < :now")
    int markExpiredById(
            @Param("id") Long id,
            @Param("pending") RegistrationStatus pending,
            @Param("expired") RegistrationStatus expired,
            @Param("now") LocalDateTime now);
//    @Query("""
// SELECT r FROM Registration r
//           WHERE r.user = :user
//           AND r.event = :event
//           ORDER BY r.registeredAt ASC
//""")
//    Registration findRegistrationLatest(User user, Event event);

    Optional<Registration> findFirstByUserAndEventAndStatusOrderByRegisteredAtAsc(
            User user, Event event, RegistrationStatus status);

    // Registration registration = registrationRepository.findById(
    //                payment.getRegistrationId()).orElseThrow();


    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Registration r where r.id in :ids order by r.id")
    List<Registration> findAllByIdForUpdate(@Param("ids") Collection<Long> ids);

}
