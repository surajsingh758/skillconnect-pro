package com.skillconnect.enrollment.dto;

import java.math.BigDecimal;
import java.util.List;

public record MyPayouts(BigDecimal earned, BigDecimal paidOut, BigDecimal lockedInRefundWindow,
                        BigDecimal payable, List<PayoutResponse> payouts) {
}
