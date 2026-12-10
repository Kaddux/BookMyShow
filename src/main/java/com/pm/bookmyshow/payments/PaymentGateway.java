package com.pm.bookmyshow.payments;

import com.pm.bookmyshow.DTO.PaymentGatewayRequest;
import com.pm.bookmyshow.DTO.PaymentGatewayResponse;
import com.pm.bookmyshow.Enum.PaymentStatus;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@Primary
public class PaymentGateway implements PaymentContract {

    @Override
    public PaymentGatewayResponse processPayment(
            PaymentGatewayRequest request) {

        return PaymentGatewayResponse.builder()
                .transactionId(UUID.randomUUID().toString())
                .status(PaymentStatus.SUCCESS)
                .message("Mock payment processed")
                .build();
    }
}
