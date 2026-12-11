package com.pm.bookmyshow.Exceptions;


import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

import static io.lettuce.core.pubsub.PubSubOutput.Type.message;

@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {

    @ExceptionHandler(UserAlreadyExistsException.class)
    ResponseEntity<ExceptionTemplateBuilder> handleUserAlreadyExistsException(UserAlreadyExistsException ex){
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.CONFLICT,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }


    @ExceptionHandler(UserNotFoundException.class)
    ResponseEntity<ExceptionTemplateBuilder> handleUserNotFoundException(UserNotFoundException ex){
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }

    @ExceptionHandler(EventNotFoundException.class)
    ResponseEntity<ExceptionTemplateBuilder> handleEventNotFoundException(EventNotFoundException ex){
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }

    @ExceptionHandler(PageNotFoundException.class)
    ResponseEntity<ExceptionTemplateBuilder> handlePageNotFoundException(PageNotFoundException ex){
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }

    @ExceptionHandler(RegistrationNotFoundException.class)
    ResponseEntity<ExceptionTemplateBuilder> handleRegistrationNotFoundException(RegistrationNotFoundException ex){
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }
    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<ExceptionTemplateBuilder> handleBadCredentials(BadCredentialsException ex) {
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.UNAUTHORIZED,
                "Invalid email or password"
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }
    @ExceptionHandler(PaymentStateException.class)
    ResponseEntity<ExceptionTemplateBuilder> handlePaymentStateException(PaymentStateException ex) {
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.CONFLICT,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }

    @ExceptionHandler(PaymentValidationException.class)
    ResponseEntity<ExceptionTemplateBuilder> handlePaymentValidationException(PaymentValidationException ex) {
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.BAD_REQUEST,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }

    @ExceptionHandler(PaymentGatewayAuthException.class)
    ResponseEntity<ExceptionTemplateBuilder> handlePaymentGatewayAuthException(PaymentGatewayAuthException ex) {
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.UNAUTHORIZED,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }

    @ExceptionHandler(PaymentGatewayException.class)
    ResponseEntity<ExceptionTemplateBuilder> handlePaymentGatewayException(PaymentGatewayException ex) {
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.INTERNAL_SERVER_ERROR,
                ex.getMessage()
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }

    @ExceptionHandler(EventSeatsExhausted.class)
    ResponseEntity<ExceptionTemplateBuilder> handleEventSeatsExhausted(EventSeatsExhausted ex) {
        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.CONFLICT,
                "No more seats left to book"
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ExceptionTemplateBuilder> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining(", "));

        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.BAD_REQUEST,
                message.isBlank() ? "Request validation failed" : message
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }
    @ExceptionHandler(RegistrationExpiredException.class)
    ResponseEntity<ExceptionTemplateBuilder> handleRegistrationExpiredException(RegistrationExpiredException ex) {

        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.CONFLICT,
                "This registration has expired, Please register again."
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }
    @ExceptionHandler(PaymentFailedException.class)
    ResponseEntity<ExceptionTemplateBuilder> handlePaymentFailedException(PaymentFailedException ex) {

        ExceptionTemplateBuilder template = new ExceptionTemplateBuilder(
                HttpStatus.PAYMENT_REQUIRED,
                "Payment failed. Please retry."
        );

        return ResponseEntity.status(template.getStatusCode()).body(template);
    }
}
