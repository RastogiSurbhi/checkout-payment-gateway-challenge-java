package com.checkout.payment.gateway.model.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import lombok.Getter;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ErrorResponse {

  private final String message;
  private final List<String> errors;

  public ErrorResponse(String message) {
    this.message = message;
    this.errors = null;
  }

  public ErrorResponse(String message, List<String> errors) {
    this.message = message;
    this.errors = errors;
  }
}
