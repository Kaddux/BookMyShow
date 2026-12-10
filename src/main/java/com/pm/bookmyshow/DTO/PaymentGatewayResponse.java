package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.Enum.PaymentStatus;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class PaymentGatewayResponse {
    private String transactionId;

    private PaymentStatus status;

    private String message;
}
