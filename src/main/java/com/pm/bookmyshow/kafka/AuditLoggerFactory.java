package com.pm.bookmyshow.kafka;

import com.pm.bookmyshow.DTO.AuditLogDTO;
import com.pm.bookmyshow.Enum.PaymentStatus;
import com.pm.bookmyshow.model.Payment;
import com.pm.bookmyshow.model.Registration;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class AuditLoggerFactory {

    public AuditLogDTO create(Payment payment, Registration registration) {
        Long eventId = registration.getEvent().getId();
        UUID userId =registration.getUser().getUserId();
        Long registrationId =  registration.getId();
        UUID paymentId =  payment.getId();
        PaymentStatus paymentStatus = payment.getStatus();

        return AuditLogDTO.builder()
                .auditId(UUID.randomUUID())
                .paymentId(paymentId)
                .eventId(eventId)
                .paymentStatus(paymentStatus)
                .userId(userId)
                .registrationId(registrationId)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
