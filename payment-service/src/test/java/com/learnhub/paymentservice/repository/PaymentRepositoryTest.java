package com.learnhub.paymentservice.repository;

import com.learnhub.paymentservice.entity.Payment;
import com.learnhub.paymentservice.entity.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class PaymentRepositoryTest {

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void findByUserId_returnsOnlyMatchingPayments() {
        paymentRepository.save(Payment.builder().userId(1L).courseId(2L).amount(new BigDecimal("10.00")).status(PaymentStatus.COMPLETED).build());
        paymentRepository.save(Payment.builder().userId(1L).courseId(3L).amount(new BigDecimal("20.00")).status(PaymentStatus.COMPLETED).build());
        paymentRepository.save(Payment.builder().userId(2L).courseId(2L).amount(new BigDecimal("30.00")).status(PaymentStatus.COMPLETED).build());

        assertThat(paymentRepository.findByUserId(1L)).hasSize(2);
        assertThat(paymentRepository.findByUserId(2L)).hasSize(1);
        assertThat(paymentRepository.findByUserId(99L)).isEmpty();
    }
}
