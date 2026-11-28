package com.skillconnect.enrollment.security;

/** The logged-in user, built from the JWT. Injected into controllers with @AuthenticationPrincipal. */
public record AuthUser(Long userId, String email, String role) {
}
