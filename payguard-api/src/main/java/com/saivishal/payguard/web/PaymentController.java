package com.saivishal.payguard.web;

import com.saivishal.payguard.ai.SummaryService;
import com.saivishal.payguard.dto.CreatePaymentRequest;
import com.saivishal.payguard.dto.PaymentResponse;
import com.saivishal.payguard.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final SummaryService summaryService;

    public PaymentController(PaymentService paymentService, SummaryService summaryService) {
        this.paymentService = paymentService;
        this.summaryService = summaryService;
    }

    @PostMapping
    public ResponseEntity<PaymentResponse> create(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreatePaymentRequest request) {
        PaymentService.CreateResult result = paymentService.create(idempotencyKey, request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(PaymentResponse.from(result.payment()));
    }

    @GetMapping("/{id}")
    public PaymentResponse get(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.get(id));
    }

    @GetMapping
    public List<PaymentResponse> listByCustomer(@RequestParam String customerId) {
        return paymentService.listByCustomer(customerId).stream()
                .map(PaymentResponse::from)
                .toList();
    }

    @PostMapping("/{id}/refund")
    public PaymentResponse refund(@PathVariable UUID id) {
        return PaymentResponse.from(paymentService.refund(id));
    }

    @GetMapping("/{id}/summary")
    public Map<String, String> summary(@PathVariable UUID id) {
        return Map.of("summary", summaryService.summarize(paymentService.get(id)));
    }
}
