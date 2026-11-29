package com.saivishal.payguard.ai;

import com.saivishal.payguard.model.Payment;
import org.springframework.stereotype.Service;

/** Deterministic summary. Used by default and as the fallback when the LLM call fails. */
@Service
public class RuleBasedSummaryService implements SummaryService {

    @Override
    public String summarize(Payment p) {
        return String.format("Payment %s for customer %s: %s %s is %s (created %s).",
                p.getId(), p.getCustomerId(), p.getAmount(), p.getCurrency(),
                p.getStatus(), p.getCreatedAt());
    }
}
