package com.learnhub.paymentservice.service.impl;

import com.learnhub.paymentservice.dto.PaymentRequest;
import com.learnhub.paymentservice.dto.PaymentResponse;
import com.learnhub.paymentservice.entity.Payment;
import com.learnhub.paymentservice.entity.PaymentStatus;
import com.learnhub.paymentservice.event.PaymentCompletedEvent;
import com.learnhub.paymentservice.event.PaymentEventPublisher;
import com.learnhub.paymentservice.exception.ResourceNotFoundException;
import com.learnhub.paymentservice.mapper.PaymentMapper;
import com.learnhub.paymentservice.repository.PaymentRepository;
import com.learnhub.paymentservice.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentMapper paymentMapper;
    private final PaymentEventPublisher eventPublisher;

    @Override
    @Transactional
    public PaymentResponse create(PaymentRequest request) {
        Payment payment = Payment.builder()
                .userId(request.userId())
                .courseId(request.courseId())
                .amount(request.amount())
                .status(PaymentStatus.COMPLETED)
                .build();
        Payment saved = paymentRepository.save(payment);
        log.info("Processed payment id={} userId={} amount={}", saved.getId(), saved.getUserId(), saved.getAmount());

        eventPublisher.publishPaymentCompleted(
                new PaymentCompletedEvent(saved.getId(), saved.getUserId(), saved.getCourseId(), saved.getAmount()));

        return paymentMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentResponse getById(Long id) {
        return paymentRepository.findById(id)
                .map(paymentMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found with id: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentResponse> getByUser(Long userId) {
        return paymentRepository.findByUserId(userId).stream()
                .map(paymentMapper::toResponse)
                .toList();
    }
}
