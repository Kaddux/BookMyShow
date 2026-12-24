package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.Enum.PaymentStatus;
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
public class AuditLogDTO {
    private UUID auditId;
    private UUID paymentId;
    private Long eventId;
    private PaymentStatus paymentStatus;
    private UUID userId;
    private Long registrationId;
    private LocalDateTime createdAt;
}
