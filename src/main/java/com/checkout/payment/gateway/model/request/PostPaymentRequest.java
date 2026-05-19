package com.checkout.payment.gateway.model.request;

import com.checkout.payment.gateway.validation.ValidExpiryDate;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString(exclude = {"cardNumber", "cvv"}) // cardNumber and CVV must never appear in logs
@ValidExpiryDate
public class PostPaymentRequest {

  @NotBlank(message = "Card number is required")
  @Pattern(regexp = "\\d{14,19}", message = "Card number must be 14-19 numeric characters")
  private String cardNumber;

  @NotNull(message = "Expiry month is required")
  @Min(value = 1, message = "Expiry month must be between 1 and 12")
  @Max(value = 12, message = "Expiry month must be between 1 and 12")
  private Integer expiryMonth;

  @NotNull(message = "Expiry year is required")
  private Integer expiryYear;

  @NotBlank(message = "Currency is required")
  @Pattern(regexp = "USD|GBP|EUR", message = "Currency must be USD, GBP or EUR")
  private String currency;

  @NotNull(message = "Amount is required")
  @Positive(message = "Amount must be greater than zero")
  private Integer amount;

  @NotBlank(message = "CVV is required")
  @Pattern(regexp = "\\d{3,4}", message = "CVV must be 3-4 numeric characters")
  private String cvv;
}
