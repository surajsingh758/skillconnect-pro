package com.skillconnect.enrollment.dto;

import com.skillconnect.enrollment.model.ChatMessage;

import java.time.LocalDateTime;

public record ChatMessageResponse(Long id, Long courseId, Long studentId, Long instructorId, Long senderId,
                                  String senderRole, String senderName, String kind, String body,
                                  LocalDateTime createdAt, LocalDateTime readAt) {

    public static ChatMessageResponse from(ChatMessage m) {
        return new ChatMessageResponse(m.getId(), m.getCourseId(), m.getStudentId(), m.getInstructorId(),
                m.getSenderId(), m.getSenderRole(), m.getSenderName(), m.getKind(), m.getBody(),
                m.getCreatedAt(), m.getReadAt());
    }
}
