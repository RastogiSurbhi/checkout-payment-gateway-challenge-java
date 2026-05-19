package com.checkout.payment.gateway.model.bank;

import lombok.AllArgsConstructor;
import lombok.Getter;
import com.fasterxml.jackson.annotation.JsonProperty;

@Getter
@AllArgsConstructor
public class BankPaymentRequest {

  @JsonProperty("card_number")
  private final String cardNumber;
  @JsonProperty("expiry_date")
  private final String expiryDate;
  private final String currency;
  private final int amount;
  private final String cvv;
}
