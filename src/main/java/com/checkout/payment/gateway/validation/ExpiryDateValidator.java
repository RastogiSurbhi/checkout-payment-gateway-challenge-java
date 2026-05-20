package com.checkout.payment.gateway.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.DateTimeException;
import java.time.YearMonth;

import com.checkout.payment.gateway.model.request.PostPaymentRequest;

public class ExpiryDateValidator implements ConstraintValidator<ValidExpiryDate, PostPaymentRequest> {

    @Override
    public boolean isValid(PostPaymentRequest request, ConstraintValidatorContext context) {
        if (request.getExpiryMonth() == null || request.getExpiryYear() == null) {
            return true; // defer to @NotNull — avoid duplicate error message
        }
        if (request.getExpiryMonth() < 1 || request.getExpiryMonth() > 12) {
            return true; // defer to @Min/@Max — avoid duplicate error message
        }
        try {
            return YearMonth.of(request.getExpiryYear(), request.getExpiryMonth())
                    .isAfter(YearMonth.now());
        } catch (DateTimeException e) {
            return false;
        }
    }
}
