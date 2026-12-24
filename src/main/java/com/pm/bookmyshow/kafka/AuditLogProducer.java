package com.pm.bookmyshow.kafka;

import com.pm.bookmyshow.DTO.AuditLogDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class AuditLogProducer {
    private final KafkaTemplate<String, AuditLogDTO> kafkaTemplate;

    @Value("${audit.topic:audit-topic}")
    private String topic;

    public void publishAudit(AuditLogDTO audit) {
        if (audit.getAuditId() == null) {
            audit.setAuditId(UUID.randomUUID());
        }
        kafkaTemplate.send(topic, audit.getAuditId().toString(), audit)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error("Failed to publish Audit event: {}", audit.getAuditId(), exception);
                        return;
                    }
                    log.info("Audit published. Topic: {}, Partition: {}, Offset: {}",
                            result.getRecordMetadata().topic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                });
    }

}
