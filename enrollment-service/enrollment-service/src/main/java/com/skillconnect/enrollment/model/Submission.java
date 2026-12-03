package com.skillconnect.enrollment.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "submissions",
        uniqueConstraints = @UniqueConstraint(name = "uk_submission", columnNames = {"assignment_id", "student_id"}))
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "student_name")
    private String studentName;

    // Text or a link (GitHub, Drive...). File upload is not part of this service.
    @Column(nullable = false, length = 4000)
    private String content;

    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;

    private Integer marks;

    @Column(length = 1000)
    private String feedback;

    @Column(name = "graded_at")
    private LocalDateTime gradedAt;

    protected Submission() {
    }

    public Submission(Long assignmentId, Long studentId, String studentName, String content) {
        this.assignmentId = assignmentId;
        this.studentId = studentId;
        this.studentName = studentName;
        this.content = content;
        this.submittedAt = LocalDateTime.now();
    }

    public void resubmit(String content) {
        this.content = content;
        this.submittedAt = LocalDateTime.now();
    }

    public void grade(int marks, String feedback) {
        this.marks = marks;
        this.feedback = feedback;
        this.gradedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getAssignmentId() { return assignmentId; }
    public Long getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public String getContent() { return content; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public Integer getMarks() { return marks; }
    public String getFeedback() { return feedback; }
    public LocalDateTime getGradedAt() { return gradedAt; }
}
