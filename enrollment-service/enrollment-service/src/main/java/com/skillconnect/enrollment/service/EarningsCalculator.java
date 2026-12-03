package com.skillconnect.enrollment.service;

import com.skillconnect.enrollment.dto.InstructorEarnings;
import com.skillconnect.enrollment.model.PaymentStatus;
import com.skillconnect.enrollment.repository.PaymentRepository;
import com.skillconnect.enrollment.repository.PayoutRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The one place that turns payments and payouts into an instructor's balance. */
@Component
@Transactional(readOnly = true)
public class EarningsCalculator {

    private final PaymentRepository payments;
    private final PayoutRepository payouts;
    private final long refundWindowDays;

    public EarningsCalculator(PaymentRepository payments, PayoutRepository payouts,
                              @Value("${app.refund-window-days}") long refundWindowDays) {
        this.payments = payments;
        this.payouts = payouts;
        this.refundWindowDays = refundWindowDays;
    }

    public InstructorEarnings forInstructor(Long instructorId) {
        Object[] row = payments.totalsForInstructor(instructorId, PaymentStatus.SUCCESS).get(0);
        long sales = ((Number) row[0]).longValue();
        BigDecimal gross = money(row[1]);
        BigDecimal earned = money(row[2]);
        BigDecimal settled = nz(payments.settledShareForInstructor(instructorId, PaymentStatus.SUCCESS, cutoff()));
        BigDecimal paid = nz(payouts.totalPaid(instructorId));
        return build(instructorId, sales, gross, earned, settled, paid);
    }

    /** Every instructor who has at least one successful payment, with their balances. */
    public List<InstructorEarnings> forAllInstructors() {
        Map<Long, BigDecimal> settled = new HashMap<>();
        for (Object[] r : payments.settledShareByInstructor(PaymentStatus.SUCCESS, cutoff())) {
            settled.put((Long) r[0], money(r[1]));
        }
        Map<Long, BigDecimal> paid = new HashMap<>();
        for (Object[] r : payouts.totalPaidByInstructor()) {
            paid.put((Long) r[0], money(r[1]));
        }
        return payments.totalsByInstructor(PaymentStatus.SUCCESS).stream().map(r -> {
            Long id = (Long) r[0];
            return build(id, ((Number) r[1]).longValue(), money(r[2]), money(r[4]),
                    settled.getOrDefault(id, BigDecimal.ZERO), paid.getOrDefault(id, BigDecimal.ZERO));
        }).toList();
    }

    private InstructorEarnings build(Long id, long sales, BigDecimal gross, BigDecimal earned,
                                     BigDecimal settled, BigDecimal paid) {
        BigDecimal locked = earned.subtract(settled).max(BigDecimal.ZERO);
        BigDecimal payable = settled.subtract(paid).max(BigDecimal.ZERO);
        return new InstructorEarnings(id, sales, gross, gross.subtract(earned), earned, paid, locked, payable);
    }

    private LocalDateTime cutoff() {
        return LocalDateTime.now().minusDays(refundWindowDays);
    }

    static BigDecimal money(Object value) {
        return value == null ? BigDecimal.ZERO : (BigDecimal) value;
    }

    static BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}
