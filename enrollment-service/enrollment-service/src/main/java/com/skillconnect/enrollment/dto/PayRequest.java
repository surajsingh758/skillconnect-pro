package com.skillconnect.enrollment.dto;

/**
 * method: UPI, CARD, NETBANKING (informational for the mock provider).
 * simulateFailure: lets you demo a failed payment with the mock provider.
 */
public record PayRequest(String method, boolean simulateFailure) {
}
