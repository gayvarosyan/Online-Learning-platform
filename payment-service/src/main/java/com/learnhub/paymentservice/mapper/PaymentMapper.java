package com.learnhub.paymentservice.mapper;

import com.learnhub.paymentservice.dto.PaymentResponse;
import com.learnhub.paymentservice.entity.Payment;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PaymentMapper {

    PaymentResponse toResponse(Payment payment);
}
