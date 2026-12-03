package com.skillconnect.enrollment.dto;

import java.time.LocalDateTime;

/** mySubmission is filled for students; submissionCount for instructors. */
public record AssignmentResponse(Long id, Long courseId, String courseTitle, Long instructorId, String title,
                                 String description, LocalDateTime dueDate, int maxMarks, LocalDateTime createdAt,
                                 SubmissionResponse mySubmission, Long submissionCount) {
}
