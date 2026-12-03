package com.skillconnect.enrollment.service;

import com.skillconnect.enrollment.dto.InstructorEarnings;
import com.skillconnect.enrollment.dto.MyPayouts;
import com.skillconnect.enrollment.dto.PayoutRequest;
import com.skillconnect.enrollment.dto.PayoutResponse;
import com.skillconnect.enrollment.exception.ApiException;
import com.skillconnect.enrollment.model.Payout;
import com.skillconnect.enrollment.repository.PayoutRepository;
import com.skillconnect.enrollment.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class PayoutService {

    private final PayoutRepository payouts;
    private final EarningsCalculator earnings;

    public PayoutService(PayoutRepository payouts, EarningsCalculator earnings) {
        this.payouts = payouts;
        this.earnings = earnings;
    }

    /** ADMIN: records that an instructor was paid. Only settled earnings (outside the refund window) can be paid. */
    @Transactional
    public PayoutResponse markPaid(AuthUser admin, PayoutRequest request) {
        InstructorEarnings balance = earnings.forInstructor(request.instructorId());
        BigDecimal payable = balance.payable();
        if (payable.signum() <= 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Nothing is payable to this instructor right now");
        }
        BigDecimal amount = request.amount() == null ? payable : request.amount();
        if (amount.compareTo(payable) > 0) {
            throw new ApiException(HttpStatus.CONFLICT, "Amount is more than the payable balance (" + payable + ")");
        }
        Payout saved = payouts.save(new Payout(request.instructorId(), amount,
                request.reference().trim(), request.note(), admin.userId()));
        return PayoutResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<PayoutResponse> list(Long instructorId) {
        List<Payout> rows = instructorId == null
                ? payouts.findTop200ByOrderByIdDesc()
                : payouts.findTop200ByInstructorIdOrderByIdDesc(instructorId);
        return rows.stream().map(PayoutResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public MyPayouts mine(Long instructorId) {
        InstructorEarnings e = earnings.forInstructor(instructorId);
        return new MyPayouts(e.earned(), e.paidOut(), e.lockedInRefundWindow(), e.payable(),
                payouts.findTop200ByInstructorIdOrderByIdDesc(instructorId).stream().map(PayoutResponse::from).toList());
    }
}
