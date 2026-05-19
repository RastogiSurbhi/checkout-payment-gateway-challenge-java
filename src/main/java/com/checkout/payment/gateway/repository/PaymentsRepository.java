package com.checkout.payment.gateway.repository;

import java.util.Optional;
import java.util.UUID;

import com.checkout.payment.gateway.model.domain.Payment;

public interface PaymentsRepository {

  void add(Payment payment);

  Optional<Payment> get(UUID id);
}
