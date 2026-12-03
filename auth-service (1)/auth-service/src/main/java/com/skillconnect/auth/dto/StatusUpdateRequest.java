package com.skillconnect.auth.dto;

import jakarta.validation.constraints.NotNull;

public record StatusUpdateRequest(@NotNull(message = "enabled is required") Boolean enabled) {
}
