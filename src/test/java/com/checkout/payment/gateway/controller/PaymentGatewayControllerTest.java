package com.checkout.payment.gateway.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.hamcrest.Matchers.startsWith;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.BankCommunicationException;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.request.PostPaymentRequest;
import com.checkout.payment.gateway.model.response.GetPaymentResponse;
import com.checkout.payment.gateway.model.response.PostPaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@WebMvcTest(PaymentGatewayController.class)
@DisplayName("Tests for Payment Gateway Controller")
class PaymentGatewayControllerTest {

  @Autowired
  private MockMvc mvc;

  @Autowired
  private ObjectMapper objectMapper;

  @MockitoBean
  private PaymentGatewayService paymentGatewayService;

  private static final String BASE_URL = "/api/v1/payments";

  // Tests for GET payment by ID endpoint
  @Test
  @DisplayName("GET /payments/{id} — returns payment details when payment exists")
  void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
    UUID id = UUID.randomUUID();

    GetPaymentResponse response = new GetPaymentResponse();
    response.setId(id);
    response.setStatus(PaymentStatus.AUTHORIZED);
    response.setCardNumberLastFour("4321");
    response.setExpiryMonth(12);
    response.setExpiryYear(2029);
    response.setCurrency("GBP");
    response.setAmount(100);

    when(paymentGatewayService.getPaymentById(eq(id))).thenReturn(response);

    mvc.perform(MockMvcRequestBuilders.get(BASE_URL + "/" + id))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(id.toString()))
        .andExpect(jsonPath("$.status").value("Authorized"))
        .andExpect(jsonPath("$.cardNumberLastFour").value("4321"))
        .andExpect(jsonPath("$.expiryMonth").value(12))
        .andExpect(jsonPath("$.expiryYear").value(2029))
        .andExpect(jsonPath("$.currency").value("GBP"))
        .andExpect(jsonPath("$.amount").value(100));
  }

  @Test
  @DisplayName("GET /payments/{id} — returns 404 when payment does not exist")
  void whenPaymentWithIdDoesNotExistThen404IsReturned() throws Exception {
    UUID id = UUID.randomUUID();
    when(paymentGatewayService.getPaymentById(eq(id)))
        .thenThrow(new PaymentNotFoundException(id.toString()));

    mvc.perform(MockMvcRequestBuilders.get(BASE_URL + "/" + id))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message").value(startsWith("Payment not found with ID:")));
  }

  // Tests for POST payment endpoint
  @Test
  @DisplayName("POST /payments — returns 201 Authorized when bank authorizes payment")
  void whenValidPaymentRequestThenAuthorizedPaymentIsReturned() throws Exception {
    when(paymentGatewayService.processPayment(any())).thenReturn(createAuthorizedPostPaymentResponse());

    mvc.perform(MockMvcRequestBuilders.post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(createValidPostPaymentRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("Authorized"))
        .andExpect(jsonPath("$.cardNumberLastFour").value("4321"))
        .andExpect(jsonPath("$.expiryMonth").value(12))
        .andExpect(jsonPath("$.expiryYear").value(2029))
        .andExpect(jsonPath("$.currency").value("GBP"))
        .andExpect(jsonPath("$.amount").value(100));
  }

  @Test
  @DisplayName("POST /payments — returns 201 Declined when bank declines payment")
  void whenValidPaymentRequestThenDeclinedPaymentIsReturned() throws Exception {
    when(paymentGatewayService.processPayment(any())).thenReturn(createDeclinedPostPaymentResponse());

    mvc.perform(MockMvcRequestBuilders.post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(createValidPostPaymentRequest())))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.status").value("Declined"))
        .andExpect(jsonPath("$.cardNumberLastFour").value("4322"));
  }

  @Test
  @DisplayName("POST /payments — returns 400 with validation errors when request is invalid")
  void whenInvalidPaymentRequestThen400IsReturned() throws Exception {
    PostPaymentRequest invalid = new PostPaymentRequest(); // all nulls — fails all @NotNull/@NotBlank

    mvc.perform(MockMvcRequestBuilders.post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(invalid)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Validation failed"))
        .andExpect(jsonPath("$.errors").isArray());
  }

  @Test
  @DisplayName("POST /payments — returns 400 when card expiry date is in the past")
  void whenExpiredCardThen400IsReturned() throws Exception {
    PostPaymentRequest request = createValidPostPaymentRequest();
    request.setExpiryYear(2020); // expired

    mvc.perform(MockMvcRequestBuilders.post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Validation failed"));
  }

  @Test
  @DisplayName("POST /payments — returns 400 when card number format is invalid")
  void whenInvalidCardNumberThen400IsReturned() throws Exception {
    PostPaymentRequest request = createValidPostPaymentRequest();
    request.setCardNumber("1234abc"); // letters not allowed

    mvc.perform(MockMvcRequestBuilders.post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Validation failed"));
  }

  @Test
  @DisplayName("POST /payments — returns 400 when currency is not supported")
  void whenUnsupportedCurrencyThen400IsReturned() throws Exception {
    PostPaymentRequest request = createValidPostPaymentRequest();
    request.setCurrency("XYZ"); // not in USD/GBP/EUR allowedlist

    mvc.perform(MockMvcRequestBuilders.post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("Validation failed"));
  }

  @Test
  @DisplayName("POST /payments — returns 503 when bank is unavailable")
  void whenBankUnavailableThen503IsReturned() throws Exception {
    when(paymentGatewayService.processPayment(any()))
        .thenThrow(new BankCommunicationException("Bank unavailable", 503));

    mvc.perform(MockMvcRequestBuilders.post(BASE_URL)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(createValidPostPaymentRequest())))
        .andExpect(status().isServiceUnavailable());
  }

  // Helper methods to create test data for POST payment tests
  private PostPaymentRequest createValidPostPaymentRequest() {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber("2222405343244321");
    request.setExpiryMonth(12);
    request.setExpiryYear(2029);
    request.setCurrency("GBP");
    request.setAmount(100);
    request.setCvv("123");
    return request;
  }

  private PostPaymentResponse createAuthorizedPostPaymentResponse() {
    return createPostPaymentResponse(PaymentStatus.AUTHORIZED, "4321");
  }

  private PostPaymentResponse createDeclinedPostPaymentResponse() {
    return createPostPaymentResponse(PaymentStatus.DECLINED, "4322");
  }

  private PostPaymentResponse createPostPaymentResponse(PaymentStatus status, String lastFour) {
    PostPaymentResponse response = new PostPaymentResponse();
    response.setId(UUID.randomUUID());
    response.setStatus(status);
    response.setCardNumberLastFour(lastFour);
    response.setExpiryMonth(12);
    response.setExpiryYear(2029);
    response.setCurrency("GBP");
    response.setAmount(100);
    return response;
  }
}
