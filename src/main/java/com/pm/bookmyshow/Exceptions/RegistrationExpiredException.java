package com.pm.bookmyshow.Exceptions;

public class RegistrationExpiredException extends RuntimeException {
    public RegistrationExpiredException(String message) {
        super(message);
    }
}
