package com.pm.bookmyshow.DTO;

import com.pm.bookmyshow.Enum.PaymentType;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Builder
public class PaymentGatewayRequest {
    private String paymentReference;

    private BigDecimal amount;

    private PaymentType paymentType;
}
