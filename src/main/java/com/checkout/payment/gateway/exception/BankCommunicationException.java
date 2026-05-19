package com.checkout.payment.gateway.exception;

import lombok.Getter;

@Getter
public class BankCommunicationException extends RuntimeException {

  private final int statusCode;

  public BankCommunicationException(String message, int statusCode) {
    super(message);
    this.statusCode = statusCode;
  }
}
