package com.learnhub.paymentservice.dto;

import com.learnhub.paymentservice.entity.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        Long userId,
        Long courseId,
        BigDecimal amount,
        PaymentStatus status,
        Instant createdAt
) {
}
