package com.skillconnect.enrollment.payment;

import com.skillconnect.enrollment.dto.PayRequest;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/** Demo provider: always succeeds unless the request asks to simulate a failure. */
@Component
public class MockPaymentProvider implements PaymentProvider {

    @Override
    public String name() {
        return "MOCK";
    }

    @Override
    public String createOrder(Long enrollmentId, BigDecimal amount) {
        return "mock_order_" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Override
    public boolean charge(String orderId, PayRequest request) {
        return request == null || !request.simulateFailure();
    }

    @Override
    public boolean refund(String orderId, BigDecimal amount) {
        return true;
    }
}