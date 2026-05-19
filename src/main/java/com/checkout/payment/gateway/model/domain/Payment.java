package com.checkout.payment.gateway.model.domain;

import lombok.*;

import java.util.UUID;

import com.checkout.payment.gateway.enums.PaymentStatus;

/**
 * Domain entity representing a processed payment.
 * Stored in the repository and used to build merchant responses.
 * 
 * This class is shaped by internal business needs and can hold
 * fields that should never be returned to merchants (e.g. processedAt).
 * 
 * CVV and full card number are never stored.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    private UUID id;
    private PaymentStatus status;
    private String cardNumberLastFour;  // String to preserve leading zeros
    private int expiryMonth;
    private int expiryYear;
    private String currency;
    private int amount;
    private String authorizationCode;   // null when declined
}
