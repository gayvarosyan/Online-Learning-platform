package com.learnhub.paymentservice.mapper;

import com.learnhub.paymentservice.dto.PaymentResponse;
import com.learnhub.paymentservice.entity.Payment;
import com.learnhub.paymentservice.entity.PaymentStatus;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class PaymentMapperTest {

    private final PaymentMapper mapper = Mappers.getMapper(PaymentMapper.class);

    @Test
    void toResponse_mapsAllFields() {
        Payment payment = Payment.builder()
                .id(10L).userId(1L).courseId(2L).amount(new BigDecimal("49.99"))
                .status(PaymentStatus.COMPLETED).createdAt(Instant.now()).build();

        PaymentResponse response = mapper.toResponse(payment);

        assertThat(response.id()).isEqualTo(10L);
        assertThat(response.userId()).isEqualTo(1L);
        assertThat(response.status()).isEqualTo(PaymentStatus.COMPLETED);
    }
}
