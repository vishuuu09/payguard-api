package com.saivishal.payguard.service;

import com.saivishal.payguard.dto.CreatePaymentRequest;
import com.saivishal.payguard.model.Payment;
import com.saivishal.payguard.model.PaymentStatus;
import com.saivishal.payguard.repo.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    PaymentRepository repository;

    @InjectMocks
    PaymentService service;

    private CreatePaymentRequest request(String amount) {
        return new CreatePaymentRequest("C1", new BigDecimal(amount), "inr");
    }

    @Test
    void smallPaymentIsCompleted() {
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        PaymentService.CreateResult result = service.create("key-1", request("250.00"));

        assertThat(result.created()).isTrue();
        assertThat(result.payment().getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        assertThat(result.payment().getCurrency()).isEqualTo("INR");
    }

    @Test
    void largePaymentIsHeldForReview() {
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        PaymentService.CreateResult result = service.create("key-2", request("100000.01"));

        assertThat(result.payment().getStatus()).isEqualTo(PaymentStatus.PENDING_REVIEW);
    }

    @Test
    void duplicateIdempotencyKeyReturnsExistingPaymentWithoutSaving() {
        Payment existing = new Payment();
        existing.setStatus(PaymentStatus.COMPLETED);
        when(repository.findByIdempotencyKey("key-3")).thenReturn(Optional.of(existing));

        PaymentService.CreateResult result = service.create("key-3", request("10.00"));

        assertThat(result.created()).isFalse();
        assertThat(result.payment()).isSameAs(existing);
        verify(repository, never()).save(any(Payment.class));
    }

    @Test
    void completedPaymentCanBeRefunded() {
        UUID id = UUID.randomUUID();
        Payment payment = new Payment();
        payment.setId(id);
        payment.setStatus(PaymentStatus.COMPLETED);
        when(repository.findById(id)).thenReturn(Optional.of(payment));
        when(repository.save(any(Payment.class))).thenAnswer(i -> i.getArgument(0));

        Payment refunded = service.refund(id);

        assertThat(refunded.getStatus()).isEqualTo(PaymentStatus.REFUNDED);
    }

    @Test
    void pendingPaymentCannotBeRefunded() {
        UUID id = UUID.randomUUID();
        Payment payment = new Payment();
        payment.setId(id);
        payment.setStatus(PaymentStatus.PENDING_REVIEW);
        when(repository.findById(id)).thenReturn(Optional.of(payment));

        assertThatThrownBy(() -> service.refund(id))
                .isInstanceOf(InvalidPaymentStateException.class);
    }

    @Test
    void unknownPaymentThrowsNotFound() {
        UUID id = UUID.randomUUID();
        when(repository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(id))
                .isInstanceOf(PaymentNotFoundException.class);
    }
}
