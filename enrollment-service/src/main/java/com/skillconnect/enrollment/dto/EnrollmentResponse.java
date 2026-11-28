package com.skillconnect.enrollment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EnrollmentResponse(Long id, Long studentId, Long courseId, String courseTitle,
                                 BigDecimal amount, String status, LocalDateTime enrollmentDate,
                                 String paymentStatus, String paymentOrderId) {
}
