package com.skillconnect.enrollment.payment;

import com.skillconnect.enrollment.dto.PayRequest;

import java.math.BigDecimal;

/** Swap implementations (mock, Razorpay, Stripe) without touching the enrollment logic. */
public interface PaymentProvider {

    String name();

    /** Creates an order at the provider and returns the provider's order id. */
    String createOrder(Long enrollmentId, BigDecimal amount);

    /** Attempts to charge the order. Returns true when the payment succeeded. */
    boolean charge(String orderId, PayRequest request);

    /** Returns the money for a paid order. Returns true when the refund went through. */
    boolean refund(String orderId, BigDecimal amount);
}