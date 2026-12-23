package com.pm.bookmyshow.kafka;


import com.pm.bookmyshow.DTO.NotificationEventDTO;
import com.pm.bookmyshow.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationConsumer {

    private final EmailService emailService;

    @KafkaListener(
            topics = "${notification.topic:NOTIFICATION-TOPIC}",
            groupId = "${spring.kafka.consumer.group-id:notification-service}"
    )
    public void consume(NotificationEventDTO event) {

        log.info(
                "Received notification event: {}",
                event.getEventId()
        );

        emailService.sendEmail(event);
    }
}
