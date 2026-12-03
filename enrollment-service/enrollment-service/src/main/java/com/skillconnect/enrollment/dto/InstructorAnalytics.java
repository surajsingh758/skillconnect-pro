package com.skillconnect.enrollment.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InstructorAnalytics(Long instructorId, long totalStudents, long enrollmentsLast7Days,
                                  BigDecimal grossSales, BigDecimal earned, BigDecimal paidOut,
                                  BigDecimal lockedInRefundWindow, BigDecimal payable,
                                  long unreadDoubts, long ungradedSubmissions,
                                  List<InstructorCoursePerformance> courses, List<DailyRevenue> earningsByDay,
                                  LocalDateTime generatedAt) {
}
