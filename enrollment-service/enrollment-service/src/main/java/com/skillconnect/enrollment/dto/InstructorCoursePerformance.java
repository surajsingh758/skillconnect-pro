package com.skillconnect.enrollment.dto;

import java.math.BigDecimal;

/** Enrollment, money and interaction numbers for one course. Views come from course-service (same courseId). */
public record InstructorCoursePerformance(Long courseId, String courseTitle,
                                          long confirmed, long pendingPayment, long cancelled,
                                          BigDecimal gross, BigDecimal earned,
                                          long unreadDoubts, long ungradedSubmissions) {
}
