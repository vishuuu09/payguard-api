package com.saivishal.payguard.ai;

import com.saivishal.payguard.model.Payment;

public interface SummaryService {
    String summarize(Payment payment);
}
