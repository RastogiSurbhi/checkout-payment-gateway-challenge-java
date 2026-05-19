package com.checkout.payment.gateway.exception;

import lombok.Getter;

@Getter
public class BankRequestException extends RuntimeException {

  private final int statusCode;

  public BankRequestException(String message, int statusCode) {
    super(message);
    this.statusCode = statusCode;
  }
}
