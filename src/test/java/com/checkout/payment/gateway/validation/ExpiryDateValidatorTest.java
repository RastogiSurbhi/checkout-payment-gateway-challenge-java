package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.model.request.PostPaymentRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Tests for Expiry Date Validator")
class ExpiryDateValidatorTest {

    private ExpiryDateValidator validator;
    private PostPaymentRequest request;

    @BeforeEach
    void setUp() {
        validator = new ExpiryDateValidator();
        request = new PostPaymentRequest();
    }

    @Test
    @DisplayName("returns true when expiry date is in the future")
    void returnsTrueForFutureDate() {
        YearMonth future = YearMonth.now().plusMonths(1);
        request.setExpiryMonth(future.getMonthValue());
        request.setExpiryYear(future.getYear());
        assertThat(validator.isValid(request, null)).isTrue();
    }

    @Test
    @DisplayName("returns false when expiry date is current month")
    void returnsFalseForCurrentMonth() {
        YearMonth now = YearMonth.now();
        request.setExpiryMonth(now.getMonthValue());
        request.setExpiryYear(now.getYear());
        assertThat(validator.isValid(request, null)).isFalse();
    }

    @Test
    @DisplayName("returns false when expiry date is in the past")
    void returnsFalseForPastDate() {
        YearMonth past = YearMonth.now().minusMonths(1);
        request.setExpiryMonth(past.getMonthValue());
        request.setExpiryYear(past.getYear());
        assertThat(validator.isValid(request, null)).isFalse();
    }

    @Test
    @DisplayName("returns true when month is null — @NotNull handles it separately")
    void returnsTrueForNullMonth() {
        request.setExpiryMonth(null);
        request.setExpiryYear(2029);
        assertThat(validator.isValid(request, null)).isTrue();
    }

    @Test
    @DisplayName("returns true when year is null — @NotNull handles it separately")
    void returnsTrueForNullYear() {
        request.setExpiryMonth(12);
        request.setExpiryYear(null);
        assertThat(validator.isValid(request, null)).isTrue();
    }
}
