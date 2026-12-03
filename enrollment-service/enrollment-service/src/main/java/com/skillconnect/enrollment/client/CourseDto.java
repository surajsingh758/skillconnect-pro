package com.skillconnect.enrollment.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

/** ownerId is the instructor (auth-service user id) who owns the course. Null for platform courses. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CourseDto(Long id, String title, BigDecimal fee, Long ownerId) {

    public CourseDto(Long id, String title, BigDecimal fee) {
        this(id, title, fee, null);
    }
}
