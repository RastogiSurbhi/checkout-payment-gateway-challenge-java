package com.checkout.payment.gateway.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.YearMonth;

import com.checkout.payment.gateway.model.request.PostPaymentRequest;

public class ExpiryDateValidator implements ConstraintValidator<ValidExpiryDate, PostPaymentRequest> {

  @Override
  public boolean isValid(PostPaymentRequest request, ConstraintValidatorContext context) {
    if (request.getExpiryMonth() == null || request.getExpiryYear() == null) {
      return true; // @NotNull on each field handles the null case separately
    }
    try {
      return YearMonth.of(request.getExpiryYear(), request.getExpiryMonth())
          .isAfter(YearMonth.now());
    } catch (Exception e) {
      return false;
    }
  }
}
