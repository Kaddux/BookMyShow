package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.Enum.PaymentStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.UUID;

@Getter
@Builder
public class PaymentResponseDTO {

    private UUID paymentId;

    private BigDecimal amount;

    private PaymentStatus status;

    private String gatewayTransactionId;

    private String orderId;

    private String keyId;
}