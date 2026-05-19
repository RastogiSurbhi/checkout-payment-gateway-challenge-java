package com.checkout.payment.gateway.model.bank;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class BankPaymentResponse {

  private boolean authorized;
  private String authorizationCode;
}
