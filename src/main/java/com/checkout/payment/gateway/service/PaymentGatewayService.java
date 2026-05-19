package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.PaymentNotFoundException;
import com.checkout.payment.gateway.model.bank.BankPaymentRequest;
import com.checkout.payment.gateway.model.bank.BankPaymentResponse;
import com.checkout.payment.gateway.model.domain.Payment;
import com.checkout.payment.gateway.model.response.GetPaymentResponse;
import com.checkout.payment.gateway.model.request.PostPaymentRequest;
import com.checkout.payment.gateway.model.response.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;

import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentGatewayService {

    private final PaymentsRepository paymentsRepository;
    private final BankClient bankClient;

    public GetPaymentResponse getPaymentById(UUID id) {
        log.debug("Retrieving payment with ID {}", id);
        return paymentsRepository.get(id)
                .map(this::toGetResponse)   // map domain → transport
                .orElseThrow(() -> new PaymentNotFoundException(id.toString()));
    }

    public PostPaymentResponse processPayment(PostPaymentRequest request) {
        String cardNumberLastFour = extractLastFour(request.getCardNumber());
        log.debug("Processing payment for card ending: {}, currency: {}, amount: {}", cardNumberLastFour, request.getCurrency(), request.getAmount());

        BankPaymentRequest bankRequest = new BankPaymentRequest(
                request.getCardNumber(),
                String.format("%02d/%d", request.getExpiryMonth(), request.getExpiryYear()),
                request.getCurrency(),
                request.getAmount(),
                request.getCvv()
        );

        BankPaymentResponse bankResponse = bankClient.processPayment(bankRequest);

        PaymentStatus status = bankResponse.isAuthorized() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED;

        Payment payment = Payment.builder()
                .id(UUID.randomUUID())
                .status(status)
                .cardNumberLastFour(cardNumberLastFour)
                .expiryMonth(request.getExpiryMonth())
                .expiryYear(request.getExpiryYear())
                .currency(request.getCurrency())
                .amount(request.getAmount())
                .authorizationCode(bankResponse.isAuthorized() ? bankResponse.getAuthorizationCode() : null)
                .build();

        paymentsRepository.add(payment);
        log.debug("Payment {} completed with status {}", payment.getId(), status);
        return toPostResponse(payment);
    }

    private String extractLastFour(String cardNumber) {
        return cardNumber.substring(cardNumber.length() - 4);
    }

    private GetPaymentResponse toGetResponse(Payment payment) {
        GetPaymentResponse response = new GetPaymentResponse();
        response.setId(payment.getId());
        response.setStatus(payment.getStatus());
        response.setCardNumberLastFour(payment.getCardNumberLastFour());
        response.setExpiryMonth(payment.getExpiryMonth());
        response.setExpiryYear(payment.getExpiryYear());
        response.setCurrency(payment.getCurrency());
        response.setAmount(payment.getAmount());
        return response;
    }

    private PostPaymentResponse toPostResponse(Payment payment) {
        PostPaymentResponse response = new PostPaymentResponse();
        response.setId(payment.getId());
        response.setStatus(payment.getStatus());
        response.setCardNumberLastFour(payment.getCardNumberLastFour());
        response.setExpiryMonth(payment.getExpiryMonth());
        response.setExpiryYear(payment.getExpiryYear());
        response.setCurrency(payment.getCurrency());
        response.setAmount(payment.getAmount());
        return response;
    }

}
