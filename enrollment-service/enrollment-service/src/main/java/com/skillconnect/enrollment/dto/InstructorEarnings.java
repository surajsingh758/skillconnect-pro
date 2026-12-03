package com.skillconnect.enrollment.dto;

import java.math.BigDecimal;

/**
 * earned = instructor's share of all successful, non-refunded payments.
 * lockedInRefundWindow = part of that still inside the refund window (cannot be paid out yet).
 * payable = settled earnings minus what was already paid out.
 */
public record InstructorEarnings(Long instructorId, long sales, BigDecimal gross, BigDecimal platformCommission,
                                 BigDecimal earned, BigDecimal paidOut, BigDecimal lockedInRefundWindow,
                                 BigDecimal payable) {
}
