package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.CreateOrderRequestDTO;
import com.pm.bookmyshow.DTO.CreateOrderResponseDTO;
import com.pm.bookmyshow.DTO.PaymentGatewayRequest;
import com.pm.bookmyshow.DTO.PaymentGatewayResponse;
import com.pm.bookmyshow.DTO.PaymentRequestDTO;
import com.pm.bookmyshow.DTO.PaymentResponseDTO;
import com.pm.bookmyshow.DTO.PaymentVerificationDTO;
import com.pm.bookmyshow.DTO.VerifyPaymentRequestDTO;
import com.pm.bookmyshow.DTO.VerifyPaymentResponseDTO;
import com.pm.bookmyshow.Enum.PaymentStatus;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.Exceptions.PaymentGatewayException;
import com.pm.bookmyshow.Exceptions.PaymentStateException;
import com.pm.bookmyshow.Exceptions.PaymentValidationException;
import com.pm.bookmyshow.Exceptions.RegistrationNotFoundException;
import com.pm.bookmyshow.model.Payment;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.payments.PaymentGateway;
import com.pm.bookmyshow.payments.RazorpayGateway;
import com.pm.bookmyshow.repository.PaymentRepository;
import com.pm.bookmyshow.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final RegistrationRepository registrationRepository;
    private final PaymentGateway paymentGateway;
    private final RazorpayGateway razorpayGateway;
    private final PaymentTransactionService transactionService;

    public PaymentResponseDTO initiatePayment(
            PaymentRequestDTO request, UUID userId) {

        List<Long> registrationIds = request.getRegistrationIds();
        List<String> keys = registrationIds.stream()
                .map(id -> request.getIdempotencyKey() + "-" + id)
                .toList();

        Payment replay = paymentRepository
                .findByIdempotencyKey(keys.get(0))
                .orElse(null);
        if (replay != null) {
            return replayResponse(replay);
        }

        List<Registration> registrations = registrationIds.stream()
                .map(id -> pendingRegistration(id, userId))
                .toList();

        BigDecimal total = registrations.stream()
                .map(this::priceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (razorpayGateway.isEnabled()) {
            return razorpayResponse(registrationIds, keys, request, total);
        }

        return mockResponse(registrationIds, registrations, keys, request, total);
    }

    public PaymentResponseDTO verifyPayment(
            PaymentVerificationDTO request, UUID userId) {

        List<Payment> payments = paymentRepository
                .findByGatewayOrderId(request.getRazorpayOrderId());
        if (payments.isEmpty()) {
            throw new PaymentStateException("Payment order not found");
        }

        for (Payment payment : payments) {
            Registration registration = registrationRepository
                    .findById(payment.getRegistrationId())
                    .orElseThrow(() -> new PaymentStateException("Payment order not found"));
            if (registration.getUser() == null
                    || !userId.equals(registration.getUser().getUserId())) {
                throw new RegistrationNotFoundException("Registration not found");
            }
        }

        Payment first = payments.get(0);
        if (payments.stream()
                .allMatch(payment -> payment.getStatus() == PaymentStatus.SUCCESS)) {
            return toDTO(first);
        }

        if (!razorpayGateway.verifySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature())) {
            throw new PaymentValidationException("Payment verification failed");
        }

        PaymentGatewayResponse verified = PaymentGatewayResponse.builder()
                .transactionId(request.getRazorpayPaymentId())
                .status(PaymentStatus.SUCCESS)
                .message("Razorpay payment verified")
                .build();

        Payment last = first;
        for (Payment payment : payments) {
            last = transactionService.updatePaymentStatus(payment.getId(), verified);
        }

        return toDTO(last);
    }

    private PaymentResponseDTO razorpayResponse(
            List<Long> registrationIds,
            List<String> keys,
            PaymentRequestDTO request,
            BigDecimal total) {

        List<Payment> payments = new ArrayList<>();

        RazorpayGateway.RazorpayOrder order = razorpayGateway.createOrder(
                payments.get(0).getId().toString(),
                total.movePointRight(2).longValueExact(),
                "INR",
                registrationIds);


        for (int index = 0; index < registrationIds.size(); index++) {
            payments.add(transactionService.createPayment(
                    registrationIds.get(index),
                    priceOf(registrationIds.get(index)),
                    request.getPaymentType(),
                    keys.get(index)));
        }

        transactionService.attachOrder(
                payments.stream().map(Payment::getId).toList(), order.id());

        return PaymentResponseDTO.builder()
                .paymentId(payments.get(0).getId())
                .amount(total)
                .status(PaymentStatus.CREATED)
                .orderId(order.id())
                .keyId(razorpayGateway.getKeyId())
                .build();
    }

    public CreateOrderResponseDTO createCheckoutOrder(CreateOrderRequestDTO request) {
        Long amount = request.getAmount();
        if (amount == null || amount < 100) {
            throw new PaymentValidationException("Amount must be at least 100 paise");
        }
        if (!razorpayGateway.isEnabled()) {
            throw new PaymentGatewayException("Razorpay is not configured");
        }

        String receipt = request.getReceipt();
        if (receipt == null || receipt.isBlank()) {
            receipt = "rcpt_" + UUID.randomUUID().toString().replace("-", "");
        }
        String currency = request.getCurrency();
        currency = currency == null || currency.isBlank()
                ? "INR"
                : currency.trim().toUpperCase(Locale.ROOT);

        RazorpayGateway.RazorpayOrder order =
                razorpayGateway.createOrder(receipt, amount, currency);

        return CreateOrderResponseDTO.builder()
                .orderId(order.id())
                .amount(order.amount())
                .currency(order.currency())
                .keyId(razorpayGateway.getKeyId())
                .receipt(receipt)
                .build();
    }

    public VerifyPaymentResponseDTO verifyCheckoutPayment(VerifyPaymentRequestDTO request) {
        if (!razorpayGateway.verifySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature())) {
            throw new PaymentValidationException("Payment verification failed");
        }

        return VerifyPaymentResponseDTO.builder()
                .success(true)
                .orderId(request.getRazorpayOrderId())
                .paymentId(request.getRazorpayPaymentId())
                .message("Payment verified")
                .build();
    }

    private PaymentResponseDTO mockResponse(
            List<Long> registrationIds,
            List<Registration> registrations,
            List<String> keys,
            PaymentRequestDTO request,
            BigDecimal total) {

        Payment first = null;
        for (int index = 0; index < registrationIds.size(); index++) {
            Payment payment = transactionService.createPayment(
                    registrationIds.get(index),
                    priceOf(registrations.get(index)),
                    request.getPaymentType(),
                    keys.get(index));

            PaymentGatewayResponse response = paymentGateway.processPayment(
                    PaymentGatewayRequest.builder()
                            .paymentReference("PAY" + payment.getId())
                            .amount(payment.getAmount())
                            .paymentType(request.getPaymentType())
                            .build());

            Payment updated = transactionService.updatePaymentStatus(payment.getId(), response);
            if (first == null) {
                first = updated;
            }
        }

        return PaymentResponseDTO.builder()
                .paymentId(first.getId())
                .amount(total)
                .status(first.getStatus())
                .gatewayTransactionId(first.getGatewayTransactionId())
                .build();
    }

    private PaymentResponseDTO replayResponse(Payment payment) {
        if (payment.getGatewayOrderId() == null) {
            return toDTO(payment);
        }

        List<Payment> payments = paymentRepository
                .findByGatewayOrderId(payment.getGatewayOrderId());
        BigDecimal total = payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        boolean paid = payments.stream()
                .allMatch(item -> item.getStatus() == PaymentStatus.SUCCESS);

        return PaymentResponseDTO.builder()
                .paymentId(payment.getId())
                .amount(total)
                .status(paid ? PaymentStatus.SUCCESS : PaymentStatus.CREATED)
                .orderId(paid ? null : payment.getGatewayOrderId())
                .keyId(paid ? null : razorpayGateway.getKeyId())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .build();
    }

    private Registration pendingRegistration(Long registrationId, UUID userId) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new RegistrationNotFoundException("Registration not found"));

        if (registration.getUser() == null
                || !userId.equals(registration.getUser().getUserId())) {
            throw new RegistrationNotFoundException("Registration not found");
        }

        if (registration.getStatus() == RegistrationStatus.EXPIRED
                || (registration.getExpiredAt() != null
                && registration.getExpiredAt().isBefore(LocalDateTime.now()))) {
            transactionService.expireRegistration(registration.getId());
            throw new PaymentStateException("Payment hold has expired");
        }

        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new PaymentStateException("Registration is not awaiting payment");
        }

        return registration;
    }

    private BigDecimal priceOf(Registration registration) {
        Integer price = registration.getEvent().getPrice();
        if (price == null) {
            throw new PaymentStateException("Event price is not set");
        }
        return BigDecimal.valueOf(price);
    }

    private BigDecimal priceOf(Long registrationId) {
        return priceOf(registrationRepository.findById(registrationId)
                .orElseThrow(() -> new RegistrationNotFoundException("Registration not found")));
    }

    private PaymentResponseDTO toDTO(Payment payment) {
        return PaymentResponseDTO.builder()
                .paymentId(payment.getId())
                .amount(payment.getAmount())
                .status(payment.getStatus())
                .gatewayTransactionId(payment.getGatewayTransactionId())
                .build();
    }
}
