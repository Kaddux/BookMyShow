package com.pm.bookmyshow.Exceptions;

public class EventSeatsExhausted extends RuntimeException {
    public EventSeatsExhausted(String message) {
        super(message);
    }
}
