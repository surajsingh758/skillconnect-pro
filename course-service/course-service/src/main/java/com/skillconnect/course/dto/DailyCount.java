package com.skillconnect.course.dto;

import java.time.LocalDate;

public record DailyCount(LocalDate date, long count) {
}
