package com.saivishal.payguard.service;

import com.saivishal.payguard.dto.CreatePaymentRequest;
import com.saivishal.payguard.model.Payment;
import com.saivishal.payguard.model.PaymentStatus;
import com.saivishal.payguard.repo.PaymentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class PaymentService {

    /** Payments above this amount are held for manual review instead of auto-completing. */
    static final BigDecimal REVIEW_THRESHOLD = new BigDecimal("100000.00");

    private final PaymentRepository repository;

    public PaymentService(PaymentRepository repository) {
        this.repository = repository;
    }

    public record CreateResult(Payment payment, boolean created) {
    }

    /**
     * Creates a payment. Calling this again with the same idempotency key returns the
     * original payment instead of creating a duplicate (safe client retries).
     */
    public CreateResult create(String idempotencyKey, CreatePaymentRequest request) {
        Optional<Payment> existing = repository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return new CreateResult(existing.get(), false);
        }

        Payment payment = new Payment();
        payment.setIdempotencyKey(idempotencyKey);
        payment.setCustomerId(request.customerId());
        payment.setAmount(request.amount().setScale(2, RoundingMode.HALF_UP));
        payment.setCurrency(request.currency().toUpperCase());
        payment.setStatus(payment.getAmount().compareTo(REVIEW_THRESHOLD) > 0
                ? PaymentStatus.PENDING_REVIEW
                : PaymentStatus.COMPLETED);
        payment.setCreatedAt(Instant.now());

        try {
            return new CreateResult(repository.save(payment), true);
        } catch (DataIntegrityViolationException e) {
            // Two concurrent requests with the same key: the unique constraint wins.
            return repository.findByIdempotencyKey(idempotencyKey)
                    .map(p -> new CreateResult(p, false))
                    .orElseThrow(() -> e);
        }
    }

    public Payment get(UUID id) {
        return repository.findById(id).orElseThrow(() -> new PaymentNotFoundException(id));
    }

    public List<Payment> listByCustomer(String customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public Payment refund(UUID id) {
        Payment payment = get(id);
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new InvalidPaymentStateException(
                    "Only COMPLETED payments can be refunded; current status is " + payment.getStatus());
        }
        payment.setStatus(PaymentStatus.REFUNDED);
        return repository.save(payment);
    }
}
