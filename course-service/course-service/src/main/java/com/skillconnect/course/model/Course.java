package com.skillconnect.course.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private String category;

    private String duration;

    private String trainer;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal fee;

    // New courses start as DRAFT. The column default makes courses that already exist in your
    // database PUBLISHED, so nothing disappears from the catalog after the upgrade.
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(20) default 'PUBLISHED'")
    private CourseStatus status = CourseStatus.DRAFT;

    // The instructor (auth-service user id) who owns this course. Null for the seeded sample courses.
    @Column(name = "owner_id")
    private Long ownerId;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    public Course() {
    }

    public Course(String title, String description, String category,
                  String duration, String trainer, BigDecimal fee) {
        this.title = title;
        this.description = description;
        this.category = category;
        this.duration = duration;
        this.trainer = trainer;
        this.fee = fee;
    }

    public Course(String title, String description, String category,
                  String duration, String trainer, BigDecimal fee, CourseStatus status) {
        this(title, description, category, duration, trainer, fee);
        this.status = status;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }
    public String getTrainer() { return trainer; }
    public void setTrainer(String trainer) { this.trainer = trainer; }
    public BigDecimal getFee() { return fee; }
    public void setFee(BigDecimal fee) { this.fee = fee; }
    public CourseStatus getStatus() { return status; }
    public void setStatus(CourseStatus status) { this.status = status; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long ownerId) { this.ownerId = ownerId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}