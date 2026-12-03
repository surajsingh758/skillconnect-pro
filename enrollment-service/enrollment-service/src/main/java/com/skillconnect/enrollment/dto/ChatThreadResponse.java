package com.skillconnect.enrollment.dto;

import java.time.LocalDateTime;

/** One conversation = one student in one course. lastMessage is null until somebody writes. */
public record ChatThreadResponse(Long courseId, String courseTitle, Long studentId, String studentName,
                                 Long instructorId, String lastMessage, String lastSenderRole,
                                 LocalDateTime lastMessageAt, long unreadCount) {
}
