package com.skillconnect.auth.security;

/** The logged-in user, built from the JWT. Use it in controllers with @AuthenticationPrincipal. */
public record AuthUser(Long userId, String email, String role) {
}
