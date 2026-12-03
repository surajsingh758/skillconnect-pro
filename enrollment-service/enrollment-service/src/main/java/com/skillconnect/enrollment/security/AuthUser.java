package com.skillconnect.enrollment.security;

/** The logged-in user, built from the JWT. Injected into controllers with @AuthenticationPrincipal. */
public record AuthUser(Long userId, String email, String role, String name) {

    public AuthUser(Long userId, String email, String role) {
        this(userId, email, role, null);
    }

    public boolean isStudent() { return "STUDENT".equals(role); }
    public boolean isInstructor() { return "INSTRUCTOR".equals(role); }
    public boolean isAdmin() { return "ADMIN".equals(role); }
}
