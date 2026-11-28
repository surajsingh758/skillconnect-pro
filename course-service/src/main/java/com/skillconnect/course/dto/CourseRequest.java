package com.skillconnect.course.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CourseRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 150, message = "Title must be at most 150 characters") String title,
        @Size(max = 2000, message = "Description must be at most 2000 characters") String description,
        @NotBlank(message = "Category is required")
        @Size(max = 60, message = "Category must be at most 60 characters") String category,
        @Size(max = 60, message = "Duration must be at most 60 characters") String duration,
        @Size(max = 100, message = "Trainer must be at most 100 characters") String trainer,
        @NotNull(message = "Fee is required")
        @DecimalMin(value = "0.0", message = "Fee cannot be negative")
        @DecimalMax(value = "1000000.0", message = "Fee is too high") BigDecimal fee) {
}