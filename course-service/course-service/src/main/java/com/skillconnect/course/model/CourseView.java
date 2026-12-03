package com.skillconnect.course.model;

import jakarta.persistence.*;

import java.time.Instant;

/** One row per course page view. viewerId is null for visitors who are not logged in. */
@Entity
@Table(name = "course_views", indexes = {
        @Index(name = "idx_course_views_course", columnList = "course_id"),
        @Index(name = "idx_course_views_time", columnList = "viewed_at")})
public class CourseView {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "course_id", nullable = false)
    private Long courseId;

    @Column(name = "viewer_id")
    private Long viewerId;

    @Column(name = "viewed_at", nullable = false)
    private Instant viewedAt;

    protected CourseView() {
    }

    public CourseView(Long courseId, Long viewerId) {
        this.courseId = courseId;
        this.viewerId = viewerId;
        this.viewedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public Long getViewerId() { return viewerId; }
    public Instant getViewedAt() { return viewedAt; }
}
