package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.exception.BankCommunicationException;
import com.checkout.payment.gateway.exception.BankRequestException;
import com.checkout.payment.gateway.model.bank.BankPaymentRequest;
import com.checkout.payment.gateway.model.bank.BankPaymentResponse;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
@RequiredArgsConstructor
public class BankClient {

  private final RestClient restClient;

  @Retryable(
    retryFor = BankCommunicationException.class,
    maxAttemptsExpression = "${bank.retry.max.attempts}",
    backoff = @Backoff(
        delayExpression = "${bank.retry.delay}",
        multiplierExpression = "${bank.retry.multiplier}",
        maxDelayExpression = "${bank.retry.max.delay}",
        randomExpression = "${bank.retry.randomized}"
    )
  )
  public BankPaymentResponse processPayment(BankPaymentRequest request) {
    log.info("Forwarding payment to bank for card ending with : {}",
            request.getCardNumber().substring(request.getCardNumber().length() - 4));
    return restClient.post()
            .uri("/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .onStatus(HttpStatusCode::is4xxClientError, (req, res) -> {
              log.error("Bank rejected the request with status code {}", res.getStatusCode());
              throw new BankRequestException(res.getStatusText(), res.getStatusCode().value());
            })
            .onStatus(HttpStatusCode::is5xxServerError, (req, res) -> {
              log.error("Bank server error with status code {}", res.getStatusCode());
              throw new BankCommunicationException(res.getStatusText(), res.getStatusCode().value());
            })
            .body(BankPaymentResponse.class);
  }
}
