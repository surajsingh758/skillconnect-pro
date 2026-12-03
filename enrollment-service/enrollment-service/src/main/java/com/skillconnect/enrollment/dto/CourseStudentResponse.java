package com.skillconnect.enrollment.dto;

import java.time.LocalDateTime;

public record CourseStudentResponse(Long studentId, String studentName, Long enrollmentId,
                                    LocalDateTime enrollmentDate, String status) {
}
