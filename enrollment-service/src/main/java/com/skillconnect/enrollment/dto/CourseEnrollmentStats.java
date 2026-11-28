package com.skillconnect.enrollment.dto;

import java.math.BigDecimal;

/** revenue = money kept from successful, non-refunded payments for this course. */
public record CourseEnrollmentStats(Long courseId, String courseTitle,
                                    long confirmed, long pendingPayment, long cancelled, long failed,
                                    BigDecimal revenue) {
}