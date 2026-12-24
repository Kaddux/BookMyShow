package com.pm.bookmyshow.schedulers;

import com.pm.bookmyshow.DTO.AuditLogDTO;
import com.pm.bookmyshow.DTO.NotificationEventDTO;
import com.pm.bookmyshow.Enum.NotificationType;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.kafka.AuditLogProducer;
import com.pm.bookmyshow.kafka.NotificationEventFactory;
import com.pm.bookmyshow.kafka.NotificationProducer;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class MarkRegistrationExpired {

    private final RegistrationRepository registrationRepository;
    private final NotificationEventFactory factory;
    private final NotificationProducer notificationProducer;
    private final AuditLogProducer auditLogProducer;

    @Scheduled(fixedDelayString = "${registration.expiry-sweep-ms:60000}")
    @Transactional
    public void expiryScheduler() {
        LocalDateTime now = LocalDateTime.now();
        List<Registration> due = registrationRepository.findPendingExpiredBefore(
                RegistrationStatus.PENDING,
                now
        );

        for (Registration registration : due) {
            int updated = registrationRepository.markExpiredById(
                    registration.getId(),
                    RegistrationStatus.PENDING,
                    RegistrationStatus.EXPIRED,
                    now
            );
            if (updated == 0 || registration.getEvent() == null || registration.getUser() == null) {
                continue;
            }

            String eventTitle = registration.getEvent().getTitle();
            NotificationEventDTO notification = factory.create(
                    NotificationType.REGISTRATION_EXPIRED,
                    registration.getEvent().getId(),
                    new NotificationEventDTO.NotificationPayload(
                            registration.getId(),
                            "REGISTRATION EXPIRATION",
                            "Your registration hold has expired for event " + eventTitle + ". Please book again.",
                            registration.getUser().getEmail(),
                            eventTitle
                    )
            );
            notificationProducer.publish(notification);
            auditLogProducer.publishAudit(AuditLogDTO.builder()
                    .auditId(UUID.randomUUID())
                    .eventId(registration.getEvent().getId())
                    .userId(registration.getUser().getUserId())
                    .registrationId(registration.getId())
                    .createdAt(LocalDateTime.now())
                    .build());
        }
    }
}
