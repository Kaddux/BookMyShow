package com.pm.bookmyshow.kafka;


import com.pm.bookmyshow.DTO.NotificationEventDTO;
import com.pm.bookmyshow.Enum.NotificationType;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Component
public class NotificationEventFactory {

    public NotificationEventDTO create(
            NotificationType eventType,
            Long eventId,
            NotificationEventDTO.NotificationPayload payload
    ) {

        return new NotificationEventDTO(eventId, payload, eventType, LocalDateTime.now());
    }
}
