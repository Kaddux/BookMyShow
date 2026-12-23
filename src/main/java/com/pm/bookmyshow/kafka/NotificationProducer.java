package com.pm.bookmyshow.kafka;

import com.pm.bookmyshow.DTO.NotificationEventDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationProducer {

    private final KafkaTemplate<String, NotificationEventDTO> kafkaTemplate;

    @Value("${notification.topic:NOTIFICATION-TOPIC}")
    private String topic;

    public void publish(NotificationEventDTO event) {
        kafkaTemplate.send(topic, event.getEventId().toString(), event)
                .whenComplete((result, exception) -> {
                    if (exception != null) {
                        log.error("Failed to publish notification event: {}",
                                event.getEventId(), exception);
                        return;
                    }
                    log.info("Notification published. Topic: {}, Partition: {}, Offset: {}",
                            result.getRecordMetadata().topic(),
                            result.getRecordMetadata().partition(),
                            result.getRecordMetadata().offset());
                });
    }
}
