package com.pm.bookmyshow.Exceptions;

public class PaymentGatewayAuthException extends RuntimeException {
    public PaymentGatewayAuthException(String message) {
        super(message);
    }
}
