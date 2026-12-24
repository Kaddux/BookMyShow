package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.AuditLogDTO;
import com.pm.bookmyshow.DTO.NotificationEventDTO;
import com.pm.bookmyshow.Enum.NotificationType;
import com.pm.bookmyshow.Enum.PaymentStatus;
import com.pm.bookmyshow.Enum.PaymentType;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.Exceptions.PaymentStateException;
import com.pm.bookmyshow.Exceptions.RegistrationExpiredException;
import com.pm.bookmyshow.kafka.AuditLogProducer;
import com.pm.bookmyshow.kafka.AuditLoggerFactory;
import com.pm.bookmyshow.kafka.NotificationEventFactory;
import com.pm.bookmyshow.kafka.NotificationProducer;
import com.pm.bookmyshow.model.Event;
import com.pm.bookmyshow.model.Payment;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.repository.EventRepository;
import com.pm.bookmyshow.repository.PaymentRepository;
import com.pm.bookmyshow.repository.RegistrationRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PaymentTransactionService {

    private final PaymentRepository paymentRepository;
    private final RegistrationRepository registrationRepository;
    private final CacheManager cacheManager;
    private final NotificationProducer notificationProducer;
    private final NotificationEventFactory factory;
    private final AuditLogProducer auditLogProducer;
    private final AuditLoggerFactory auditLoggerFactory;

    @Transactional
    public Payment createPayment(
            Long registrationId,
            BigDecimal amount,
            PaymentType method,
            String idempotencyKey,
            String holdId,
            String gatewayOrderId) {

        Payment payment = new Payment();

        payment.setRegistrationId(registrationId);
        payment.setAmount(amount);
        payment.setPaymentMethod(method);
        payment.setStatus(PaymentStatus.CREATED);
        payment.setIdempotencyKey(idempotencyKey);
        payment.setHoldId(holdId);
        payment.setGatewayOrderId(gatewayOrderId);

        Payment saved = paymentRepository.save(payment);
        Registration registration = registrationRepository.findById(registrationId).orElse(null);
        if (registration != null) {
            auditLogProducer.publishAudit(auditLoggerFactory.create(saved, registration));
        }
        return saved;
    }

    @Transactional
    public List<Payment> confirmPayments(List<UUID> paymentIds, String gatewayTransactionId) {
        List<Payment> payments = paymentRepository.findAllByIdForUpdate(paymentIds);
        if (payments.size() != paymentIds.size()) {
            throw new PaymentStateException("Payment order not found");
        }

        List<Payment> pending = payments.stream()
                .filter(payment -> payment.getStatus() != PaymentStatus.SUCCESS)
                .toList();
        if (pending.isEmpty()) {
            return payments;
        }

        List<Long> registrationIds = pending.stream()
                .map(Payment::getRegistrationId)
                .distinct()
                .sorted()
                .toList();

        Map<Long, Registration> registrations = registrationRepository
                .findAllByIdForUpdate(registrationIds)
                .stream()
                .collect(Collectors.toMap(Registration::getId, Function.identity()));

        if (registrations.size() != registrationIds.size()) {
            throw new PaymentStateException("Payment order not found");
        }

        LocalDateTime now = LocalDateTime.now();

        for (Payment payment : pending) {
            Registration registration = registrations.get(payment.getRegistrationId());

            if (payment.getHoldId() == null
                    || !payment.getHoldId().equals(registration.getHoldId())) {
                throw new RegistrationExpiredException(
                        "Registration Expired, You'll be refunded if any amount deducted");
            }

            if (registration.getStatus() == RegistrationStatus.EXPIRED
                    || (registration.getExpiredAt() != null
                    && registration.getExpiredAt().isBefore(now))) {
                throw new RegistrationExpiredException(
                        "Registration Expired, You'll be refunded if any amount deducted");
            }

            if (registration.getStatus() == RegistrationStatus.CANCELLED) {
                throw new PaymentStateException("Registration is cancelled");
            }

            if (registration.getStatus() != RegistrationStatus.PENDING
                    && registration.getStatus() != RegistrationStatus.CONFIRMED) {
                throw new PaymentStateException("Registration is not awaiting payment");
            }
        }

        for (Payment payment : pending) {
            Registration registration = registrations.get(payment.getRegistrationId());

            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setGatewayTransactionId(gatewayTransactionId);
            paymentRepository.save(payment);

            if (registration.getStatus() != RegistrationStatus.CONFIRMED) {
                registration.setStatus(RegistrationStatus.CONFIRMED);
                registration.setExpiredAt(null);
                registrationRepository.save(registration);
                NotificationEventDTO notification = factory.create(NotificationType.REGISTRATION_CONFIRMED,registration.getEvent().getId(),
                        new NotificationEventDTO.NotificationPayload(registration.getId(), "REGISTRATION CONFIRMATION",
                                "Your registration has been confirmed for event " + registration.getEvent().getTitle(),
                                registration.getUser().getEmail(), registration.getEvent().getTitle()
                        ));
                notificationProducer.publish(notification);
            }

            auditLogProducer.publishAudit(auditLoggerFactory.create(payment, registration));

            evictCaches(registration);
        }

        return payments;
    }

    @Transactional
    public void attachOrder(List<UUID> paymentIds, String gatewayOrderId) {
        List<Payment> payments = paymentRepository.findAllById(paymentIds);
        for (Payment payment : payments) {
            payment.setGatewayOrderId(gatewayOrderId);
            if (payment.getStatus() != PaymentStatus.SUCCESS) {
                payment.setStatus(PaymentStatus.CREATED);
            }
        }
        paymentRepository.saveAll(payments);
    }

    @Transactional
    public boolean expireRegistration(Long registrationId) {
        Registration registration = registrationRepository.findByIdForUpdate(registrationId)
                .orElseThrow();

        if (registration.getStatus() == RegistrationStatus.PENDING) {
            registration.setStatus(RegistrationStatus.EXPIRED);
            registrationRepository.save(registration);
            auditLogProducer.publishAudit(AuditLogDTO.builder()
                    .auditId(UUID.randomUUID())
                    .eventId(registration.getEvent().getId())
                    .userId(registration.getUser().getUserId())
                    .registrationId(registration.getId())
                    .createdAt(LocalDateTime.now())
                    .build());
            evictCaches(registration);
            return true;
        }
        return false;
    }

    private void evictCaches(Registration registration) {
        if (cacheManager == null) {
            return;
        }
        Cache registrations = cacheManager.getCache("registrations");
        if (registrations != null) {
            registrations.evict(registration.getId());
        }
        if (registration.getEvent() != null) {
            Cache events = cacheManager.getCache("events");
            if (events != null) {
                events.evict(registration.getEvent().getId());
            }
        }
        Cache trending = cacheManager.getCache("trendingEvents");
        if (trending != null) {
            trending.clear();
        }
    }
}
