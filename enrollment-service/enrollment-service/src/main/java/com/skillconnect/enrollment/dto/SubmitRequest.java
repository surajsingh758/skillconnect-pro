package com.skillconnect.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitRequest(
        @NotBlank(message = "Submission cannot be empty")
        @Size(max = 4000, message = "Submission must be at most 4000 characters") String content) {
}
