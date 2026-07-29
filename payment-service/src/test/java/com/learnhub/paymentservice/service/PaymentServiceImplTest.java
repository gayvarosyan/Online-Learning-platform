package com.learnhub.paymentservice.service;

import com.learnhub.paymentservice.dto.PaymentRequest;
import com.learnhub.paymentservice.dto.PaymentResponse;
import com.learnhub.paymentservice.entity.Payment;
import com.learnhub.paymentservice.entity.PaymentStatus;
import com.learnhub.paymentservice.event.PaymentCompletedEvent;
import com.learnhub.paymentservice.event.PaymentEventPublisher;
import com.learnhub.paymentservice.exception.ResourceNotFoundException;
import com.learnhub.paymentservice.mapper.PaymentMapper;
import com.learnhub.paymentservice.repository.PaymentRepository;
import com.learnhub.paymentservice.service.impl.PaymentServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class PaymentServiceImplTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private PaymentMapper paymentMapper;

    @Mock
    private PaymentEventPublisher eventPublisher;

    @InjectMocks
    private PaymentServiceImpl paymentService;

    @Test
    void create_marksCompletedAndPublishesEvent() {
        PaymentRequest request = new PaymentRequest(1L, 2L, new BigDecimal("49.99"));
        Payment saved = Payment.builder()
                .id(10L).userId(1L).courseId(2L).amount(new BigDecimal("49.99"))
                .status(PaymentStatus.COMPLETED).createdAt(Instant.now()).build();
        PaymentResponse response = new PaymentResponse(10L, 1L, 2L, new BigDecimal("49.99"),
                PaymentStatus.COMPLETED, saved.getCreatedAt());

        when(paymentRepository.save(any(Payment.class))).thenReturn(saved);
        when(paymentMapper.toResponse(saved)).thenReturn(response);

        PaymentResponse result = paymentService.create(request);

        assertThat(result.status()).isEqualTo(PaymentStatus.COMPLETED);

        ArgumentCaptor<Payment> persisted = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(persisted.capture());
        assertThat(persisted.getValue().getStatus()).isEqualTo(PaymentStatus.COMPLETED);

        ArgumentCaptor<PaymentCompletedEvent> event = ArgumentCaptor.forClass(PaymentCompletedEvent.class);
        verify(eventPublisher).publishPaymentCompleted(event.capture());
        assertThat(event.getValue().paymentId()).isEqualTo(10L);
    }

    @Test
    void getById_throwsWhenMissing() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentService.getById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
