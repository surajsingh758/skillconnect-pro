package com.skillconnect.enrollment.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CourseDto(Long id, String title, BigDecimal fee) {
}
