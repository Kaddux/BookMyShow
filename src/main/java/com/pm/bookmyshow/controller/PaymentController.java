package com.pm.bookmyshow.controller;

import com.pm.bookmyshow.DTO.PaymentRequestDTO;
import com.pm.bookmyshow.DTO.PaymentResponseDTO;
import com.pm.bookmyshow.DTO.PaymentVerificationDTO;
import com.pm.bookmyshow.security.AppUserPrincipal;
import com.pm.bookmyshow.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/initiate")
    public ResponseEntity<PaymentResponseDTO> initiatePayment(
            @AuthenticationPrincipal AppUserPrincipal me,
            @Valid @RequestBody PaymentRequestDTO request) {

        return ResponseEntity.ok(
                paymentService.initiatePayment(request, me.getUserId())
        );
    }

    @PostMapping("/verify")
    public ResponseEntity<PaymentResponseDTO> verifyPayment(
            @AuthenticationPrincipal AppUserPrincipal me,
            @Valid @RequestBody PaymentVerificationDTO request) {

        return ResponseEntity.ok(
                paymentService.verifyPayment(request, me.getUserId())
        );
    }
}
