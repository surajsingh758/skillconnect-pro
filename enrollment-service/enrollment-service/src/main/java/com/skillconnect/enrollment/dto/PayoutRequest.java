package com.skillconnect.enrollment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** amount is optional: leave it out to pay the instructor's whole payable balance. */
public record PayoutRequest(
        @NotNull(message = "instructorId is required") Long instructorId,
        @DecimalMin(value = "0.01", message = "Amount must be positive") BigDecimal amount,
        @NotBlank(message = "Reference (UPI transaction id) is required")
        @Size(max = 100, message = "Reference must be at most 100 characters") String reference,
        @Size(max = 500, message = "Note must be at most 500 characters") String note) {
}
