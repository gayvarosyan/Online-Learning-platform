package com.learnhub.paymentservice.service;

import com.learnhub.paymentservice.dto.PaymentRequest;
import com.learnhub.paymentservice.dto.PaymentResponse;

import java.util.List;

public interface PaymentService {

    PaymentResponse create(PaymentRequest request);

    PaymentResponse getById(Long id);

    List<PaymentResponse> getByUser(Long userId);
}
