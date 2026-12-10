package com.pm.bookmyshow.controller;

import com.pm.bookmyshow.DTO.CreateOrderRequestDTO;
import com.pm.bookmyshow.DTO.CreateOrderResponseDTO;
import com.pm.bookmyshow.DTO.VerifyPaymentRequestDTO;
import com.pm.bookmyshow.DTO.VerifyPaymentResponseDTO;
import com.pm.bookmyshow.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RazorpayCheckoutController {

    private final PaymentService paymentService;

    @PostMapping("/create-order")
    public ResponseEntity<CreateOrderResponseDTO> createOrder(
            @Valid @RequestBody CreateOrderRequestDTO request) {

        return ResponseEntity.ok(paymentService.createCheckoutOrder(request));
    }

    @PostMapping("/verify-payment")
    public ResponseEntity<VerifyPaymentResponseDTO> verifyPayment(
            @Valid @RequestBody VerifyPaymentRequestDTO request) {

        return ResponseEntity.ok(paymentService.verifyCheckoutPayment(request));
    }
}
