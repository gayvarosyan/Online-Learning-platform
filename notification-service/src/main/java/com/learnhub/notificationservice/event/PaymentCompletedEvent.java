package com.learnhub.notificationservice.event;

import java.math.BigDecimal;

public record PaymentCompletedEvent(
        Long paymentId,
        Long userId,
        Long courseId,
        BigDecimal amount
) {
}
