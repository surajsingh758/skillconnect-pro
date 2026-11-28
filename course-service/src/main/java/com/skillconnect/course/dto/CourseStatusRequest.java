package com.skillconnect.course.dto;

import com.skillconnect.course.model.CourseStatus;
import jakarta.validation.constraints.NotNull;

public record CourseStatusRequest(@NotNull(message = "status is required") CourseStatus status) {
}