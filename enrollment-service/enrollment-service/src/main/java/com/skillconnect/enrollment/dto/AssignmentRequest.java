package com.skillconnect.enrollment.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record AssignmentRequest(
        @NotNull(message = "courseId is required") Long courseId,
        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must be at most 150 characters") String title,
        @Size(max = 2000, message = "Description must be at most 2000 characters") String description,
        LocalDateTime dueDate,
        @NotNull(message = "maxMarks is required")
        @Min(value = 1, message = "maxMarks must be at least 1")
        @Max(value = 1000, message = "maxMarks must be at most 1000") Integer maxMarks) {
}
