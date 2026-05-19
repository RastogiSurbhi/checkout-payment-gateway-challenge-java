package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.bank.BankPaymentResponse;
import com.checkout.payment.gateway.model.domain.Payment;
import com.checkout.payment.gateway.model.request.PostPaymentRequest;
import com.checkout.payment.gateway.model.response.GetPaymentResponse;
import com.checkout.payment.gateway.model.response.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests for Payment Gateway Service")
class PaymentGatewayServiceTest {

    @Mock
    private PaymentsRepository paymentsRepository;

    @Mock
    private BankClient bankClient;

    @InjectMocks
    private PaymentGatewayService paymentGatewayService;

    private Payment payment;
    private PostPaymentRequest request;
    private BankPaymentResponse authorizedBankResponse;
    private BankPaymentResponse declinedBankResponse;

    @BeforeEach
    void setUp() {
        payment = Payment.builder()
                .id(UUID.randomUUID())
                .status(PaymentStatus.AUTHORIZED)
                .cardNumberLastFour("8877")
                .expiryMonth(12)
                .expiryYear(2029)
                .currency("GBP")
                .amount(100)
                .build();

        request = new PostPaymentRequest();
        request.setCardNumber("2222405343248877");
        request.setExpiryMonth(12);
        request.setExpiryYear(2029);
        request.setCurrency("GBP");
        request.setAmount(100);
        request.setCvv("123");

        authorizedBankResponse = new BankPaymentResponse();
        authorizedBankResponse.setAuthorized(true);
        authorizedBankResponse.setAuthorizationCode("xyz-f56-gh9");

        declinedBankResponse = new BankPaymentResponse();
        declinedBankResponse.setAuthorized(false);
    }

    @Test
    @DisplayName("returns correct payment when found by payment ID")
    void returnsPaymentWhenFound() {
        when(paymentsRepository.get(payment.getId())).thenReturn(Optional.of(payment));

        GetPaymentResponse response = paymentGatewayService.getPaymentById(payment.getId());

        assertThat(response.getId()).isEqualTo(payment.getId());
        assertThat(response.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(response.getCardNumberLastFour()).isEqualTo("8877");
    }

    @Test
    @DisplayName("throws PaymentNotFoundException when payment ID does not exist")
    void throwsExceptionWhenPaymentNotFound() {
        UUID unknownId = UUID.randomUUID();
        when(paymentsRepository.get(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> paymentGatewayService.getPaymentById(unknownId))
                .isInstanceOf(PaymentNotFoundException.class)
                .hasMessageContaining(unknownId.toString());
    }

    @Test
    @DisplayName("returns AUTHORIZED status when bank approves payment")
    void returnsAuthorizedStatusWhenBankApproves() {
        when(bankClient.processPayment(any())).thenReturn(authorizedBankResponse);

        PostPaymentResponse response = paymentGatewayService.processPayment(request);

        assertThat(response.getStatus()).isEqualTo(PaymentStatus.AUTHORIZED);
        assertThat(response.getCardNumberLastFour()).isEqualTo("8877");
    }

    @Test
    @DisplayName("returns DECLINED status when bank declines payment")
    void returnsDeclinedStatusWhenBankDeclines() {
        when(bankClient.processPayment(any())).thenReturn(declinedBankResponse);

        PostPaymentResponse response = paymentGatewayService.processPayment(request);

        assertThat(response.getStatus()).isEqualTo(PaymentStatus.DECLINED);
    }

    @Test
    @DisplayName("stores and returns only last 4 digits of card number")
    void returnsOnlyLastFourDigitsOfCardNumber() {
        when(bankClient.processPayment(any())).thenReturn(authorizedBankResponse);

        PostPaymentResponse response = paymentGatewayService.processPayment(request);

        assertThat(response.getCardNumberLastFour()).isEqualTo("8877");
        assertThat(response.getCardNumberLastFour()).hasSize(4);
    }
}
