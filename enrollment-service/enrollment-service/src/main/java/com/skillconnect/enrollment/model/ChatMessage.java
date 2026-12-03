package com.skillconnect.enrollment.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * One message in a student <-> instructor conversation. A conversation is identified by
 * (courseId, studentId); the instructor is always the owner of the course.
 */
@Entity
@Table(name = "chat_messages", indexes = {
        @Index(name = "idx_chat_thread", columnList = "course_id, student_id"),
        @Index(name = "idx_chat_instructor", columnList = "instructor_id")})
public class ChatMessage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "instructor_id", nullable = false)
    private Long instructorId;

    @Column(name = "sender_id", nullable = false)
    private Long senderId;

    // STUDENT or INSTRUCTOR
    @Column(name = "sender_role", nullable = false, length = 20)
    private String senderRole;

    @Column(name = "sender_name")
    private String senderName;

    // DOUBT or GENERAL
    @Column(nullable = false, length = 20)
    private String kind;

    @Column(nullable = false, length = 2000)
    private String body;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    protected ChatMessage() {
    }

    public ChatMessage(Long courseId, Long studentId, Long instructorId, Long senderId,
                       String senderRole, String senderName, String kind, String body) {
        this.courseId = courseId;
        this.studentId = studentId;
        this.instructorId = instructorId;
        this.senderId = senderId;
        this.senderRole = senderRole;
        this.senderName = senderName;
        this.kind = kind;
        this.body = body;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public Long getStudentId() { return studentId; }
    public Long getInstructorId() { return instructorId; }
    public Long getSenderId() { return senderId; }
    public String getSenderRole() { return senderRole; }
    public String getSenderName() { return senderName; }
    public String getKind() { return kind; }
    public String getBody() { return body; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReadAt() { return readAt; }
}
