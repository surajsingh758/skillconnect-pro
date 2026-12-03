package com.skillconnect.enrollment.config;

import com.skillconnect.enrollment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Payments created before the commission split existed count as 100% platform money, so the totals add up. */
@Component
public class PaymentSplitBackfill implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PaymentSplitBackfill.class);

    private final PaymentRepository payments;

    public PaymentSplitBackfill(PaymentRepository payments) {
        this.payments = payments;
    }

    @Override
    public void run(String... args) {
        int updated = payments.backfillLegacySplit(BigDecimal.ZERO);
        if (updated > 0) {
            log.info("Backfilled the commission split on {} older payments", updated);
        }
    }
}
