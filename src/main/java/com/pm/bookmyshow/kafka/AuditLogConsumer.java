package com.pm.bookmyshow.kafka;

import com.pm.bookmyshow.DTO.AuditLogDTO;
import com.pm.bookmyshow.model.AuditLog;
import com.pm.bookmyshow.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuditLogConsumer {

    private final AuditRepository auditLogRepository;
    private final PaymentRepository paymentRepository;
    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @KafkaListener(
            topics = "${audit.topic:audit-topic}",
            groupId = "${audit.consumer.group-id:audit-service}"
    )
    public void consume(
            AuditLogDTO audit,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        if (auditLogRepository.existsById(audit.getAuditId())) {
            log.info("Audit event already stored. auditId={} topic={} partition={} offset={}",
                    audit.getAuditId(), topic, partition, offset);
            return;
        }

        AuditLog entity = new AuditLog();
        entity.setAuditId(audit.getAuditId());
        entity.setPaymentStatus(audit.getPaymentStatus());
        entity.setCreatedAt(LocalDateTime.now());

        if (audit.getPaymentId() != null) {
            entity.setPayment(paymentRepository.getReferenceById(audit.getPaymentId()));
        }
        if (audit.getRegistrationId() != null) {
            entity.setRegistration(registrationRepository.getReferenceById(audit.getRegistrationId()));
        }
        if (audit.getEventId() != null) {
            entity.setEvent(eventRepository.getReferenceById(audit.getEventId()));
        }
        if (audit.getUserId() != null) {
            entity.setUser(userRepository.getReferenceById(audit.getUserId()));
        }

        auditLogRepository.save(entity);

        log.info("Audit event stored. auditId={} paymentId={} registrationId={} topic={} partition={} offset={}",
                audit.getAuditId(), audit.getPaymentId(), audit.getRegistrationId(),
                topic, partition, offset);
    }
}