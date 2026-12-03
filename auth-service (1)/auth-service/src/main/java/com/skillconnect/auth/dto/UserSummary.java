package com.skillconnect.auth.dto;

import com.skillconnect.auth.model.User;

/** Public-safe view of a user: just enough to show a name next to a chat message or a course. */
public record UserSummary(Long id, String name, String role) {

    public static UserSummary from(User user) {
        return new UserSummary(user.getId(), user.getName(), user.getRole().name());
    }
}
