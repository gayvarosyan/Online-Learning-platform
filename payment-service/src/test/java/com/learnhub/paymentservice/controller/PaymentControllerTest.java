package com.learnhub.paymentservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnhub.paymentservice.dto.PaymentRequest;
import com.learnhub.paymentservice.dto.PaymentResponse;
import com.learnhub.paymentservice.entity.PaymentStatus;
import com.learnhub.paymentservice.service.PaymentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private PaymentService paymentService;

    @Test
    void create_returns201() throws Exception {
        PaymentRequest request = new PaymentRequest(1L, 2L, new BigDecimal("49.99"));
        PaymentResponse response = new PaymentResponse(10L, 1L, 2L, new BigDecimal("49.99"),
                PaymentStatus.COMPLETED, Instant.now());
        when(paymentService.create(any())).thenReturn(response);

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("COMPLETED"));
    }

    @Test
    void create_returns400OnInvalidPayload() throws Exception {
        PaymentRequest invalid = new PaymentRequest(null, null, new BigDecimal("0"));

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }
}
