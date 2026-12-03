package com.skillconnect.enrollment.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record GradeRequest(
        @NotNull(message = "marks is required") @Min(value = 0, message = "marks cannot be negative") Integer marks,
        @Size(max = 1000, message = "Feedback must be at most 1000 characters") String feedback) {
}
