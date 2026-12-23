package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.Enum.NotificationType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NotificationEventDTO {

    @NotNull
    private Long eventId;

    @NotNull
    private NotificationPayload payload;

    @NotNull
    private NotificationType notificationType;

    @NotNull
    private LocalDateTime createdAt;


    public record NotificationPayload(

            Long registrationId,

            String subject,

            String message,

            String recipientEmail,

            String eventName

    ) {}
}
