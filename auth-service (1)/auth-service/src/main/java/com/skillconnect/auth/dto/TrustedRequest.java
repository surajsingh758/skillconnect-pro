package com.skillconnect.auth.dto;

import jakarta.validation.constraints.NotNull;

public record TrustedRequest(@NotNull(message = "trusted is required") Boolean trusted) {
}