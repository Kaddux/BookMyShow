package com.pm.bookmyshow.repository;

import com.pm.bookmyshow.model.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymentRepository extends JpaRepository<Payment,UUID> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByRegistrationId(Long registrationId);

    List<Payment> findByGatewayOrderId(String gatewayOrderId);

    Optional<Payment> findFirstByRegistrationIdAndHoldIdOrderByCreatedAtDesc(
            Long registrationId, String holdId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id in :ids order by p.id")
    List<Payment> findAllByIdForUpdate(@Param("ids") Collection<UUID> ids);
}
