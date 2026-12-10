package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.PaymentGatewayResponse;
import com.pm.bookmyshow.Enum.PaymentStatus;
import com.pm.bookmyshow.Enum.PaymentType;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.Exceptions.RegistrationExpiredException;
import com.pm.bookmyshow.model.Payment;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.repository.PaymentRepository;
import com.pm.bookmyshow.repository.RegistrationRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentTransactionService {

    private final PaymentRepository paymentRepository;
    private final RegistrationRepository registrationRepository;
    private final CacheManager cacheManager;

    @Transactional
    public Payment createPayment(
            Long registrationId,
            BigDecimal amount,
            PaymentType method,
            String idempotencyKey) {

        Payment payment = new Payment();

        payment.setRegistrationId(registrationId);
        payment.setAmount(amount);
        payment.setPaymentMethod(method);
        payment.setStatus(PaymentStatus.CREATED);
        payment.setIdempotencyKey(idempotencyKey);

        return paymentRepository.save(payment);
    }

    @Transactional
    public Payment updatePaymentStatus(
            UUID paymentId,
            PaymentGatewayResponse response) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow();

        payment.setStatus(response.getStatus());
        payment.setGatewayTransactionId(response.getTransactionId());


        Registration registration = registrationRepository.findById(
                payment.getRegistrationId()).orElseThrow();

        if(registration.getStatus() == RegistrationStatus.EXPIRED){
            throw new RegistrationExpiredException("Registration Expired");
        }

        if (response.getStatus() == PaymentStatus.SUCCESS) {
            registration.setStatus(RegistrationStatus.CONFIRMED);
            registration.setExpiredAt(null);
            registrationRepository.save(registration);
            evictCaches(registration);
        }

        return paymentRepository.save(payment);
    }

    @Transactional
    public void attachOrder(List<UUID> paymentIds, String gatewayOrderId) {
        List<Payment> payments = paymentRepository.findAllById(paymentIds);
        for (Payment payment : payments) {
            payment.setGatewayOrderId(gatewayOrderId);
        }
        paymentRepository.saveAll(payments);
    }

    @Transactional
    public void expireRegistration(Long registrationId) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow();

        if (registration.getStatus() == RegistrationStatus.PENDING) {
            registration.setStatus(RegistrationStatus.EXPIRED);
            registrationRepository.save(registration);
            evictCaches(registration);
        }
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
        Cache paged = cacheManager.getCache("registrations_paged");
        if (paged != null) {
            paged.clear();
        }
    }
}
