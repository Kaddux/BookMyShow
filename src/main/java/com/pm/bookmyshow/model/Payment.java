package com.pm.bookmyshow.model;

import com.pm.bookmyshow.Enum.PaymentStatus;
import com.pm.bookmyshow.Enum.PaymentType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Table(name = "payments")
    public class Payment {

        @Id
        @GeneratedValue(strategy = GenerationType.UUID)
        private UUID id;

        private Long registrationId;

        @Column(nullable = false, precision = 12, scale = 2)
        private BigDecimal amount;

        @Enumerated(EnumType.STRING)
        private PaymentStatus status;

        @Enumerated(EnumType.STRING)
        private PaymentType paymentMethod;

        @Column(nullable = false, unique = true)
        private String idempotencyKey;

        private String gatewayOrderId;

        private String gatewayTransactionId;

        @Column(name = "hold_id")
        private String holdId;

        private LocalDateTime createdAt;

        private LocalDateTime updatedAt;

        @PrePersist
        public void onCreate() {
            createdAt = LocalDateTime.now();
            updatedAt = createdAt;
        }

        @PreUpdate
        public void onUpdate() {
            updatedAt = LocalDateTime.now();
        }
    }
