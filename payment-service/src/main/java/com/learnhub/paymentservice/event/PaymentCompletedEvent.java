package com.learnhub.paymentservice.event;

import java.math.BigDecimal;

public record PaymentCompletedEvent(
        Long paymentId,
        Long userId,
        Long courseId,
        BigDecimal amount
) {
}
