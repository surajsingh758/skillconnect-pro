package com.skillconnect.auth.dto;

import com.skillconnect.auth.model.Role;
import jakarta.validation.constraints.NotNull;

public record RoleUpdateRequest(@NotNull(message = "role is required") Role role) {
}
