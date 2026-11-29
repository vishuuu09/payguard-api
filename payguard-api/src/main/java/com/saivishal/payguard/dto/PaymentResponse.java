package com.saivishal.payguard.dto;

import com.saivishal.payguard.model.Payment;
import com.saivishal.payguard.model.PaymentStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PaymentResponse(
        UUID id,
        String customerId,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        Instant createdAt) {

    public static PaymentResponse from(Payment p) {
        return new PaymentResponse(p.getId(), p.getCustomerId(), p.getAmount(),
                p.getCurrency(), p.getStatus(), p.getCreatedAt());
    }
}
