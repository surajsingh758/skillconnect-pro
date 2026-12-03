package com.skillconnect.enrollment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdminAnalytics(BigDecimal grossRevenue, BigDecimal platformCommission, BigDecimal instructorEarnings,
                             BigDecimal paidOut, BigDecimal payableNow, BigDecimal refunded,
                             long confirmedEnrollments, long pendingPayments, long enrollmentsLast7Days,
                             BigDecimal revenueLast7Days, List<DailyRevenue> revenueByDay,
                             List<CourseEnrollmentStats> topCourses, List<InstructorEarnings> instructors,
                             LocalDateTime generatedAt) {
}
