package com.skillconnect.enrollment.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "assignments", indexes = @Index(name = "idx_assignment_course", columnList = "course_id"))
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "course_title", nullable = false)
    private String courseTitle;

    @Column(name = "instructor_id", nullable = false)
    private Long instructorId;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "max_marks", nullable = false)
    private int maxMarks;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Assignment() {
    }

    public Assignment(Long courseId, String courseTitle, Long instructorId, String title,
                      String description, LocalDateTime dueDate, int maxMarks) {
        this.courseId = courseId;
        this.courseTitle = courseTitle;
        this.instructorId = instructorId;
        this.title = title;
        this.description = description;
        this.dueDate = dueDate;
        this.maxMarks = maxMarks;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public String getCourseTitle() { return courseTitle; }
    public Long getInstructorId() { return instructorId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDateTime getDueDate() { return dueDate; }
    public int getMaxMarks() { return maxMarks; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
