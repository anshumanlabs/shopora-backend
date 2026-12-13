package com.shopora.order.api;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.shopora.order.dto.CreateOrderRequest;
import com.shopora.order.dto.OrderResponse;
import com.shopora.order.service.OrderService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
class OrderControllerTest {

  @Mock private OrderService orderService;

  @InjectMocks private OrderController orderController;

  private MockMvc mockMvc;

  private ObjectMapper objectMapper = new ObjectMapper();

  @BeforeEach
  void setUp() {
    mockMvc = MockMvcBuilders.standaloneSetup(orderController).build();
  }

  private CreateOrderRequest request() {
    return new CreateOrderRequest(
        List.of(new CreateOrderRequest.CreateOrderItem("p-1", 2)),
        new CreateOrderRequest.CreateShippingAddress(
            "A", "a@b.com", "9999999999", "addr", "city", "state", "123456"));
  }

  private OrderResponse response() {
    return response(null);
  }

  private OrderResponse response(String returnStatus) {
    return new OrderResponse(
        "ord-1",
        "user-1",
        List.of(),
        null,
        new BigDecimal("100.00"),
        BigDecimal.ZERO,
        new BigDecimal("49.00"),
        new BigDecimal("149.00"),
        returnStatus == null ? "PENDING_PAYMENT" : "DELIVERED",
        returnStatus,
        returnStatus == null ? "PENDING" : "SUCCESS",
        "2026-01-01T00:00:00");
  }

  @Test
  void createOrderReturnsCreated() throws Exception {
    when(orderService.createOrder(anyString(), argThat(r -> r.items().size() == 1)))
        .thenReturn(response());

    mockMvc
        .perform(
            post("/api/orders")
                .header("X-User-Id", "user-1")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value("ord-1"))
        .andExpect(jsonPath("$.paymentStatus").value("PENDING"));
  }

  @Test
  void getOrderReturnsOk() throws Exception {
    when(orderService.getOrder("user-1", "ord-1")).thenReturn(response());

    mockMvc
        .perform(get("/api/orders/ord-1").header("X-User-Id", "user-1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("ord-1"));
  }

  @Test
  void listByUserIdReturnsOrders() throws Exception {
    when(orderService.getOrdersByUser("user-1")).thenReturn(List.of(response()));

    mockMvc
        .perform(get("/api/orders").header("X-User-Id", "user-1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value("ord-1"));
  }

  @Test
  void requestReturnReturnsUpdatedOrder() throws Exception {
    when(orderService.requestReturn("user-1", "ord-1")).thenReturn(response("INITIATED"));

    mockMvc
        .perform(post("/api/orders/ord-1/return").header("X-User-Id", "user-1"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value("ord-1"))
        .andExpect(jsonPath("$.orderStatus").value("DELIVERED"))
        .andExpect(jsonPath("$.returnStatus").value("INITIATED"));
  }
}
