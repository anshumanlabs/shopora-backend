package com.shopora.payment.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.shopora.payment.dto.PaymentRequest;
import com.shopora.payment.dto.PaymentResponse;
import com.shopora.payment.service.PaymentService;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class PaymentControllerTest {

  @Mock private PaymentService paymentService;

  @InjectMocks private PaymentController paymentController;

  private MockMvc mockMvc;

  private ObjectMapper objectMapper = new ObjectMapper();

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.standaloneSetup(paymentController).build();
  }

  private PaymentRequest request() {
    return new PaymentRequest("ord-1", "tok_123", "MOCK_GATEWAY");
  }

  private PaymentResponse response(String paymentStatus) {
    return new PaymentResponse(
        "pay-1",
        "ord-1",
        paymentStatus,
        "MOCK_GATEWAY",
        new BigDecimal("100.00"),
        "INR",
        "2026-01-01T00:00:00",
        paymentStatus.equals("SUCCESS") ? "2026-01-01T00:00:05" : null,
        "Mock sandbox payment. Do not use real cards.");
  }

  @Test
  void createPaymentReturnsCreated() throws Exception {
    when(paymentService.createPayment(anyString(), any())).thenReturn(response("PENDING"));

    mockMvc
        .perform(
            post("/api/payments")
                .header("X-User-Id", "user-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.paymentId").value("pay-1"))
        .andExpect(jsonPath("$.status").value("PENDING"))
        .andExpect(jsonPath("$.currency").value("INR"));
  }

  @Test
  void getPaymentStatusReturnsOk() throws Exception {
    when(paymentService.getPayment("user-1", "pay-1")).thenReturn(response("SUCCESS"));

    mockMvc
        .perform(get("/api/payments/pay-1").header("X-User-Id", "user-1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.paymentId").value("pay-1"))
        .andExpect(jsonPath("$.status").value("SUCCESS"));
  }

  @Test
  void getPaymentByOrderReturnsOk() throws Exception {
    when(paymentService.getPaymentByOrder("user-1", "ord-1"))
        .thenReturn(response("PENDING"));

    mockMvc
        .perform(get("/api/payments").param("orderId", "ord-1").header("X-User-Id", "user-1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.orderId").value("ord-1"))
        .andExpect(jsonPath("$.status").value("PENDING"));
  }

  @Test
  void publicPaymentStatusMutationEndpointIsNotAvailable() throws Exception {
    mockMvc
        .perform(
            patch("/api/payments/pay-1/status")
                .header("X-User-Id", "user-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SUCCESS\"}"))
        .andExpect(status().isNotFound());
  }
}
