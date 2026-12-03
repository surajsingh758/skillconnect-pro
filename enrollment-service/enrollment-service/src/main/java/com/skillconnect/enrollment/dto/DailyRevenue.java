package com.skillconnect.enrollment.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/** One point of the revenue chart. For an instructor, only instructorShare matters. */
public record DailyRevenue(LocalDate date, long sales, BigDecimal gross,
                           BigDecimal platformCommission, BigDecimal instructorShare) {
}
