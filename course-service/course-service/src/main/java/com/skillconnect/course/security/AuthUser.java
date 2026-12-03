package com.skillconnect.course.security;

/** The logged-in user, built from the JWT. Injected into controllers with @AuthenticationPrincipal. */
public record AuthUser(Long userId, String email, String role, String name, boolean trusted) {

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean isInstructor() {
        return "INSTRUCTOR".equals(role);
    }
}
