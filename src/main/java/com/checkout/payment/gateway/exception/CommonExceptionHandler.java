package com.checkout.payment.gateway.exception;

import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import com.checkout.payment.gateway.model.response.ErrorResponse;

@Slf4j
@ControllerAdvice
public class CommonExceptionHandler {

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
    List<String> errors = new ArrayList<>();
    ex.getBindingResult().getFieldErrors()
        .forEach(e -> errors.add(e.getField() + ": " + e.getDefaultMessage()));
    ex.getBindingResult().getGlobalErrors()
        .forEach(e -> errors.add(e.getDefaultMessage()));
    return new ResponseEntity<>(new ErrorResponse("Validation failed", errors), HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(PaymentNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleNotFoundException(PaymentNotFoundException ex) {
    log.error("Payment not found: {}", ex.getMessage());
    return new ResponseEntity<>(new ErrorResponse(ex.getMessage()), HttpStatus.NOT_FOUND);
  }

  @ExceptionHandler(BankRequestException.class)
  public ResponseEntity<ErrorResponse> handleBankRequestException(BankRequestException ex) {
    log.error("Bank rejected the payment request: {}", ex.getMessage());
    return new ResponseEntity<>(new ErrorResponse("Payment processing failed"), HttpStatus.BAD_GATEWAY);
  }

  @ExceptionHandler(BankCommunicationException.class)
  public ResponseEntity<ErrorResponse> handleBankCommunicationException(BankCommunicationException ex) {
    log.error("Bank is unavailable after all retry attempts: {}", ex.getMessage());
    return new ResponseEntity<>(new ErrorResponse("Payment service is temporarily unavailable"), HttpStatus.SERVICE_UNAVAILABLE);
  }

  @ExceptionHandler(Exception.class)
  public ResponseEntity<ErrorResponse> handleGenericException(Exception ex) {
    log.error("Unexpected error: {}", ex.getMessage());
    return new ResponseEntity<>(new ErrorResponse("An unexpected error occurred"),
        HttpStatus.INTERNAL_SERVER_ERROR);
  }
}
