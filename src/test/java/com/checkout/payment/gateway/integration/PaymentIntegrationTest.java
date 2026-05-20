package com.checkout.payment.gateway.integration;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import com.checkout.payment.gateway.model.domain.Payment;
import com.checkout.payment.gateway.model.request.PostPaymentRequest;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import com.github.tomakehurst.wiremock.junit5.WireMockTest;

import static org.assertj.core.api.Assertions.assertThat;


@SpringBootTest(
        properties = {
            "bank.simulator.url=http://localhost:8089",
            "bank.retry.max.attempts=3",
            "bank.retry.delay=2",         // 2ms — instant retries in tests
            "bank.retry.multiplier=1",
            "bank.retry.max.delay=10",
            "bank.retry.randomized=true"
        },
        webEnvironment = SpringBootTest.WebEnvironment.MOCK
)
@AutoConfigureMockMvc
@WireMockTest(httpPort = 8089)
@DisplayName("Integration tests for Payment Gateway")
class PaymentIntegrationTest {

    private static final String BASE_URL = "/api/v1/payments";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private PaymentsRepository paymentsRepository;


    // Authorized payment flow
    @Test
    @DisplayName("POST then GET — authorized payment is stored and retrievable")
    void fullAuthorizedPaymentFlow() throws Exception {
        stubFor(WireMock.post(urlEqualTo("/payments"))
                .willReturn(okJson("""
                        {"authorized": true, "authorization_code": "abc-123-x60"}
                        """)));

        MvcResult postResult = mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validPostPaymentRequest("2222405343248877"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Authorized"))
                .andExpect(jsonPath("$.cardNumberLastFour").value("8877"))
                .andExpect(jsonPath("$.id").exists())
                .andReturn();

        String paymentId = objectMapper.readTree(
                postResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get(BASE_URL + "/" + paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(paymentId))
                .andExpect(jsonPath("$.status").value("Authorized"))
                .andExpect(jsonPath("$.cardNumberLastFour").value("8877"));
    }

    // Declined payment flow
    @Test
    @DisplayName("POST then GET — declined payment is stored and retrievable")
    void fullDeclinedPaymentFlow() throws Exception {
        stubFor(WireMock.post(urlEqualTo("/payments"))
                .willReturn(okJson("""
                        {"authorized": false, "authorization_code": ""}
                        """)));

        MvcResult postResult = mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validPostPaymentRequest("2222405343248878"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("Declined"))
                .andReturn();

        String paymentId = objectMapper.readTree(
                postResult.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get(BASE_URL + "/" + paymentId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("Declined"));
    }

    // Bank unavailable — retry 3 times then 503
    @Test
    @DisplayName("bank 503 triggers 3 retry attempts then returns 503 to client")
    void bankUnavailableRetriesAndReturns503() throws Exception {
        stubFor(WireMock.post(urlEqualTo("/payments")).willReturn(serviceUnavailable()));

        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validPostPaymentRequest("2222405343248870"))))
                .andExpect(status().isServiceUnavailable());

        // verify bank was called 3 times (initial + 2 retries)
        verify(3, postRequestedFor(urlEqualTo("/payments")));
    }

    // Validation stops request before bank is called
    @Test
    @DisplayName("invalid request is rejected without calling the bank")
    void invalidRequestNeverReachesBank() throws Exception {
        mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PostPaymentRequest())))
                .andExpect(status().isBadRequest());

        verify(0, postRequestedFor(urlEqualTo("/payments")));
    }

    // Full card number never in response
    @Test
    @DisplayName("full card number never appears in POST response")
    void fullCardNumberNeverInResponse() throws Exception {
        stubFor(WireMock.post(urlEqualTo("/payments"))
                .willReturn(okJson("""
                        {"authorized": true, "authorization_code": "abc-123"}
                        """)));

        String responseBody = mockMvc.perform(post(BASE_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validPostPaymentRequest("2222405343248877"))))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        org.assertj.core.api.Assertions.assertThat(responseBody)
                .doesNotContain("2222405343248877")
                .doesNotContain("123");
    }

    @Test
    @DisplayName("authorization code from bank is correctly deserialized and stored")
    void authorizationCodeIsDeserializedAndStored() throws Exception {
        stubFor(WireMock.post(urlEqualTo("/payments"))
                .willReturn(okJson("""
                    {"authorized": true, "authorization_code": "auth-code-999"}
                    """)));

    MvcResult result = mockMvc.perform(post(BASE_URL)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(validPostPaymentRequest("2222405343248877"))))
            .andExpect(status().isCreated())
            .andReturn();

    UUID paymentId = UUID.fromString(
            objectMapper.readTree(result.getResponse().getContentAsString())
                    .get("id").asText());

    Payment stored = paymentsRepository.get(paymentId).orElseThrow();
    assertThat(stored.getAuthorizationCode()).isEqualTo("auth-code-999");
}

    // Helper method
    private PostPaymentRequest validPostPaymentRequest(String cardNumber) {
        PostPaymentRequest request = new PostPaymentRequest();
        request.setCardNumber(cardNumber);
        request.setExpiryMonth(12);
        request.setExpiryYear(2029);
        request.setCurrency("GBP");
        request.setAmount(100);
        request.setCvv("123");
        return request;
    }
}
