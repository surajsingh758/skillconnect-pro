package com.skillconnect.auth.dto;

import com.skillconnect.auth.model.User;

public record UserResponse(Long id, String name, String email, String role,
                           boolean enabled, String upiId, boolean trusted) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(),
                user.getRole().name(), user.isEnabled(), user.getUpiId(), user.isTrusted());
    }
}