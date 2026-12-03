package com.skillconnect.enrollment.dto;

import com.skillconnect.enrollment.model.Submission;

import java.time.LocalDateTime;

public record SubmissionResponse(Long id, Long assignmentId, Long studentId, String studentName, String content,
                                 LocalDateTime submittedAt, Integer marks, String feedback, LocalDateTime gradedAt) {

    public static SubmissionResponse from(Submission s) {
        return new SubmissionResponse(s.getId(), s.getAssignmentId(), s.getStudentId(), s.getStudentName(),
                s.getContent(), s.getSubmittedAt(), s.getMarks(), s.getFeedback(), s.getGradedAt());
    }
}
