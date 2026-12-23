package com.pm.bookmyshow.service;

import com.pm.bookmyshow.DTO.*;
import com.pm.bookmyshow.Enum.NotificationType;
import com.pm.bookmyshow.Enum.PaymentStatus;
import com.pm.bookmyshow.Enum.RegistrationStatus;
import com.pm.bookmyshow.Exceptions.PaymentGatewayException;
import com.pm.bookmyshow.Exceptions.PaymentStateException;
import com.pm.bookmyshow.Exceptions.PaymentValidationException;
import com.pm.bookmyshow.Exceptions.RegistrationNotFoundException;
import com.pm.bookmyshow.kafka.NotificationEventFactory;
import com.pm.bookmyshow.kafka.NotificationProducer;
import com.pm.bookmyshow.model.Payment;
import com.pm.bookmyshow.model.Registration;
import com.pm.bookmyshow.payments.RazorpayGateway;
import com.pm.bookmyshow.repository.PaymentRepository;
import com.pm.bookmyshow.repository.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final RegistrationRepository registrationRepository;
    private final RazorpayGateway razorpayGateway;
    private final PaymentTransactionService transactionService;
    private final NotificationProducer notificationProducer;
    private final NotificationEventFactory factory;

    public PaymentResponseDTO initiatePayment(
            PaymentRequestDTO request, UUID userId) {

        List<Long> registrationIds = request.getRegistrationIds();
        List<Registration> registrations = registrationIds.stream()
                .map(id -> ownedRegistration(id, userId))
                .toList();

        List<String> keys = registrationIds.stream()
                .map(id -> request.getIdempotencyKey() + "-" + id)
                .toList();

        Payment replay = paymentRepository
                .findByIdempotencyKey(keys.get(0))
                .orElse(null);
        if (replay != null) {
            if (!owns(replay, userId)) {
                throw new RegistrationNotFoundException("Registration not found");
            }
            return replayResponse(replay);
        }

        if (razorpayGateway.isEnabled()) {
            return razorpayResponse(registrations, keys, request);
        }

        List<Registration> payable = registrations.stream()
                .map(this::pendingRegistration)
                .toList();
        BigDecimal total = totalOf(payable);

        return mockResponse(payable, keys, request, total);
    }

    public PaymentResponseDTO verifyPayment(
            PaymentVerificationDTO request, UUID userId) {

        List<Payment> payments = paymentRepository
                .findByGatewayOrderId(request.getRazorpayOrderId());
        if (payments.isEmpty()) {
            throw new PaymentStateException("Payment order not found");
        }

        for (Payment payment : payments) {
            ownedRegistration(payment.getRegistrationId(), userId);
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

        RazorpayGateway.RazorpayPayment gatewayPayment =
                razorpayGateway.fetchPayment(request.getRazorpayPaymentId());

        long expectedAmount = totalOfPayments(payments)
                .movePointRight(2)
                .longValueExact();

        if (!request.getRazorpayOrderId().equals(gatewayPayment.orderId())
                || gatewayPayment.amount() != expectedAmount
                || !"INR".equals(gatewayPayment.currency())
                || (!gatewayPayment.captured()
                && !"captured".equals(gatewayPayment.status()))) {
            throw new PaymentValidationException("Payment verification failed");
        }

        List<Payment> confirmed = transactionService.confirmPayments(
                payments.stream().map(Payment::getId).toList(),
                request.getRazorpayPaymentId());

        return toDTO(confirmed.get(confirmed.size() - 1));
    }

    public CreateOrderResponseDTO createCheckoutOrder(CreateOrderRequestDTO request) {
        Long amount = request.getAmount();
        if (amount == null || amount < 100) {
            throw new PaymentValidationException("Amount must be at least 100 paise");
        }

        String currency = request.getCurrency();
        currency = currency == null || currency.isBlank()
                ? "INR"
                : currency.trim().toUpperCase(Locale.ROOT);
        if (!"INR".equals(currency)) {
            throw new PaymentValidationException("Only INR is supported");
        }

        if (!razorpayGateway.isEnabled()) {
            throw new PaymentGatewayException("Razorpay is not configured");
        }

        String receipt = request.getReceipt();
        if (receipt == null || receipt.isBlank()) {
            receipt = receipt();
        }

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

        RazorpayGateway.RazorpayPayment payment =
                razorpayGateway.fetchPayment(request.getRazorpayPaymentId());
        RazorpayGateway.RazorpayOrder order =
                razorpayGateway.fetchOrder(request.getRazorpayOrderId());

        if (!request.getRazorpayOrderId().equals(payment.orderId())
                || order.amount() != payment.amount()
                || !"INR".equals(order.currency())
                || !"INR".equals(payment.currency())
                || (!payment.captured() && !"captured".equals(payment.status()))) {
            throw new PaymentValidationException("Payment verification failed");
        }

        return VerifyPaymentResponseDTO.builder()
                .success(true)
                .orderId(request.getRazorpayOrderId())
                .paymentId(request.getRazorpayPaymentId())
                .message("Payment verified")
                .build();
    }

    private PaymentResponseDTO razorpayResponse(
            List<Registration> registrations,
            List<String> keys,
            PaymentRequestDTO request) {

        List<Payment> existing = new ArrayList<>();
        boolean allExist = true;

        for (Registration registration : registrations) {
            Payment payment = paymentRepository
                    .findFirstByRegistrationIdAndHoldIdOrderByCreatedAtDesc(
                            registration.getId(), registration.getHoldId())
                    .orElse(null);
            if (payment == null) {
                allExist = false;
            } else {
                existing.add(payment);
            }
        }

        if (allExist) {
            boolean allSuccess = existing.stream()
                    .allMatch(payment -> payment.getStatus() == PaymentStatus.SUCCESS);
            if (allSuccess) {
                return groupResponse(existing, true, null);
            }
            registrations.forEach(this::ensureHoldIsLive);
            return existingResponse(existing);
        }

        if (existing.stream()
                .anyMatch(payment -> payment.getStatus() == PaymentStatus.SUCCESS)) {
            throw new PaymentStateException("Payment is already in progress");
        }

        List<Registration> payable = registrations.stream()
                .map(this::pendingRegistration)
                .toList();
        BigDecimal total = totalOf(payable);

        RazorpayGateway.RazorpayOrder order = razorpayGateway.createOrder(
                receipt(),
                total.movePointRight(2).longValueExact(),
                "INR",
                payable.stream().map(Registration::getId).toList());

        List<Payment> payments = new ArrayList<>();
        List<UUID> attach = new ArrayList<>();

        try {
            for (int index = 0; index < payable.size(); index++) {
                Registration registration = payable.get(index);
                Payment existingPayment = paymentRepository
                        .findFirstByRegistrationIdAndHoldIdOrderByCreatedAtDesc(
                                registration.getId(), registration.getHoldId())
                        .orElse(null);

                if (existingPayment != null) {
                    payments.add(existingPayment);
                    attach.add(existingPayment.getId());
                } else {
                    payments.add(transactionService.createPayment(
                            registration.getId(),
                            priceOf(registration),
                            request.getPaymentType(),
                            keys.get(index),
                            registration.getHoldId(),
                            order.id()));
                }
            }
        } catch (DataIntegrityViolationException ex) {
            List<Payment> recovered = existingPayments(payable);
            if (recovered != null) {
                return existingResponse(recovered);
            }
            throw new PaymentStateException("Payment is already in progress");
        }

        if (!attach.isEmpty()) {
            transactionService.attachOrder(attach, order.id());
        }

        return groupResponse(payments, false, order.id());
    }

    private PaymentResponseDTO mockResponse(
            List<Registration> registrations,
            List<String> keys,
            PaymentRequestDTO request,
            BigDecimal total) {

        List<Payment> payments = new ArrayList<>();
        for (int index = 0; index < registrations.size(); index++) {
            Registration registration = registrations.get(index);
            payments.add(transactionService.createPayment(
                    registration.getId(),
                    priceOf(registration),
                    request.getPaymentType(),
                    keys.get(index),
                    registration.getHoldId(),
                    null));
        }

        List<Payment> confirmed = transactionService.confirmPayments(
                payments.stream().map(Payment::getId).toList(),
                "PAY" + UUID.randomUUID());

        Payment first = confirmed.get(0);

        return PaymentResponseDTO.builder()
                .paymentId(first.getId())
                .amount(total)
                .status(first.getStatus())
                .gatewayTransactionId(first.getGatewayTransactionId())
                .build();
    }

    private PaymentResponseDTO existingResponse(List<Payment> payments) {
        boolean allSuccess = payments.stream()
                .allMatch(payment -> payment.getStatus() == PaymentStatus.SUCCESS);
        if (allSuccess) {
            return groupResponse(payments, true, null);
        }

        if (payments.stream()
                .anyMatch(payment -> payment.getStatus() == PaymentStatus.SUCCESS)) {
            throw new PaymentStateException("Payment is already in progress");
        }

        String existingOrderId = payments.stream()
                .map(Payment::getGatewayOrderId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);

        boolean sameOrder = existingOrderId != null && payments.stream()
                .allMatch(payment -> Objects.equals(payment.getGatewayOrderId(), existingOrderId));

        String orderId = existingOrderId;

        if (!sameOrder) {
            RazorpayGateway.RazorpayOrder order = razorpayGateway.createOrder(
                    receipt(),
                    totalOfPayments(payments).movePointRight(2).longValueExact(),
                    "INR",
                    payments.stream().map(Payment::getRegistrationId).toList());
            orderId = order.id();
        }

        transactionService.attachOrder(
                payments.stream().map(Payment::getId).toList(), orderId);

        return groupResponse(payments, false, orderId);
    }

    private PaymentResponseDTO replayResponse(Payment payment) {
        if (payment.getGatewayOrderId() == null) {
            return toDTO(payment);
        }

        List<Payment> payments = paymentRepository
                .findByGatewayOrderId(payment.getGatewayOrderId());
        if (payments.isEmpty()) {
            return toDTO(payment);
        }

        boolean paid = payments.stream()
                .allMatch(item -> item.getStatus() == PaymentStatus.SUCCESS);

        return groupResponse(payments, paid, payment.getGatewayOrderId());
    }

    private PaymentResponseDTO groupResponse(
            List<Payment> payments, boolean paid, String orderId) {
        Payment first = payments.get(0);

        return PaymentResponseDTO.builder()
                .paymentId(first.getId())
                .amount(totalOfPayments(payments))
                .status(paid ? PaymentStatus.SUCCESS : PaymentStatus.CREATED)
                .orderId(paid ? null : orderId)
                .keyId(paid ? null : razorpayGateway.getKeyId())
                .gatewayTransactionId(first.getGatewayTransactionId())
                .build();
    }

    private Registration ownedRegistration(Long registrationId, UUID userId) {
        Registration registration = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new RegistrationNotFoundException("Registration not found"));

        if (registration.getUser() == null
                || !userId.equals(registration.getUser().getUserId())) {
            throw new RegistrationNotFoundException("Registration not found");
        }

        return registration;
    }

    private boolean owns(Payment payment, UUID userId) {
        return registrationRepository.findById(payment.getRegistrationId())
                .map(registration -> registration.getUser() != null
                        && userId.equals(registration.getUser().getUserId()))
                .orElse(false);
    }

    private List<Payment> existingPayments(List<Registration> registrations) {
        List<Payment> payments = new ArrayList<>();
        for (Registration registration : registrations) {
            Payment payment = paymentRepository
                    .findFirstByRegistrationIdAndHoldIdOrderByCreatedAtDesc(
                            registration.getId(), registration.getHoldId())
                    .orElse(null);
            if (payment == null) {
                return null;
            }
            payments.add(payment);
        }
        return payments;
    }

    private Registration pendingRegistration(Registration registration) {
        ensureHoldIsLive(registration);
        if (registration.getStatus() != RegistrationStatus.PENDING) {
            throw new PaymentStateException("Registration is not awaiting payment");
        }
        return registration;
    }

    private void ensureHoldIsLive(Registration registration) {
        if (registration.getStatus() == RegistrationStatus.EXPIRED
                || (registration.getExpiredAt() != null
                && registration.getExpiredAt().isBefore(LocalDateTime.now()))) {
            if (transactionService.expireRegistration(registration.getId())) {
                NotificationEventDTO notification = factory.create(NotificationType.REGISTRATION_EXPIRED, registration.getEvent().getId(),
                        new NotificationEventDTO.NotificationPayload(registration.getId(), "REGISTRATION EXPIRATION",
                                "Your registration hold has expired for event " + registration.getEvent().getTitle() + ". Please book again.",
                                registration.getUser().getEmail(), registration.getEvent().getTitle()
                        ));
                notificationProducer.publish(notification);
            }
            throw new PaymentStateException("Payment hold has expired");
        }
        if (registration.getStatus() == RegistrationStatus.CANCELLED) {
            throw new PaymentStateException("Registration is not awaiting payment");
        }
    }

    private BigDecimal totalOf(List<Registration> registrations) {
        return registrations.stream()
                .map(this::priceOf)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal totalOfPayments(List<Payment> payments) {
        return payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal priceOf(Registration registration) {
        Integer price = registration.getEvent().getPrice();
        if (price == null) {
            throw new PaymentStateException("Event price is not set");
        }
        return BigDecimal.valueOf(price);
    }

    private String receipt() {
        return "rcpt_" + UUID.randomUUID().toString().replace("-", "").substring(0, 24);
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
