package com.skillconnect.enrollment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** studentId is only needed when an instructor writes (a student always writes as themselves). kind: DOUBT or GENERAL. */
public record ChatMessageRequest(
        @NotNull(message = "courseId is required") Long courseId,
        Long studentId,
        @NotBlank(message = "Message cannot be empty")
        @Size(max = 2000, message = "Message must be at most 2000 characters") String body,
        String kind) {
}
