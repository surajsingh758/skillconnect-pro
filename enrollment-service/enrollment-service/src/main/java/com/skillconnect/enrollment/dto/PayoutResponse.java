package com.skillconnect.enrollment.dto;

import com.skillconnect.enrollment.model.Payout;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PayoutResponse(Long id, Long instructorId, BigDecimal amount, String reference,
                             String note, Long paidBy, LocalDateTime paidAt) {

    public static PayoutResponse from(Payout p) {
        return new PayoutResponse(p.getId(), p.getInstructorId(), p.getAmount(), p.getReference(),
                p.getNote(), p.getPaidBy(), p.getPaidAt());
    }
}
