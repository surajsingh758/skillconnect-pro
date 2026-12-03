package com.skillconnect.course.dto;

import com.skillconnect.course.model.Course;

import java.math.BigDecimal;
import java.time.Instant;

public record CourseResponse(Long id, String title, String description, String category,
                             String duration, String trainer, BigDecimal fee, String status,
                             Long ownerId, Instant createdAt, Instant updatedAt) {

    public static CourseResponse from(Course c) {
        return new CourseResponse(c.getId(), c.getTitle(), c.getDescription(), c.getCategory(),
                c.getDuration(), c.getTrainer(), c.getFee(), c.getStatus().name(),
                c.getOwnerId(), c.getCreatedAt(), c.getUpdatedAt());
    }
}
