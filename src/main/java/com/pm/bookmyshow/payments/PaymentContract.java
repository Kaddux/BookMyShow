package com.pm.bookmyshow.payments;

import com.pm.bookmyshow.DTO.PaymentGatewayRequest;
import com.pm.bookmyshow.DTO.PaymentGatewayResponse;

public interface PaymentContract {
    PaymentGatewayResponse processPayment(PaymentGatewayRequest request);
}
