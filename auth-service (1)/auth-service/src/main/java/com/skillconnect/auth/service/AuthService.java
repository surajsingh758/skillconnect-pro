package com.skillconnect.auth.service;

import com.skillconnect.auth.dto.AuthResponse;
import com.skillconnect.auth.dto.ChangePasswordRequest;
import com.skillconnect.auth.dto.LoginRequest;
import com.skillconnect.auth.dto.RegisterRequest;
import com.skillconnect.auth.dto.UserResponse;
import com.skillconnect.auth.exception.ApiException;
import com.skillconnect.auth.model.Role;
import com.skillconnect.auth.model.User;
import com.skillconnect.auth.repository.UserRepository;
import com.skillconnect.auth.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final String DISABLED_MESSAGE = "Your account has been disabled. Contact an administrator";

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokens;

    public AuthService(UserRepository users, PasswordEncoder encoder,
                       JwtService jwtService, RefreshTokenService refreshTokens) {
        this.users = users;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.refreshTokens = refreshTokens;
    }

    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        // Public registration creates a STUDENT (default) or an INSTRUCTOR. ADMIN is never allowed here.
        Role role = req.role() == null ? Role.STUDENT : req.role();
        if (role == Role.ADMIN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Admin accounts cannot be created through registration");
        }
        User user = users.save(new User(req.name().trim(), email, encoder.encode(req.password()), role));
        return toResponse(user);
    }

    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = users.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        // Checked after the password, so a wrong password never reveals whether an account is disabled
        if (!user.isEnabled()) {
            throw new ApiException(HttpStatus.FORBIDDEN, DISABLED_MESSAGE);
        }
        return toResponse(user);
    }

    // Not @Transactional on purpose: see RefreshTokenService.consume
    public AuthResponse refresh(String rawRefreshToken) {
        Long userId = refreshTokens.consume(rawRefreshToken);
        User user = findUser(userId, HttpStatus.UNAUTHORIZED);
        if (!user.isEnabled()) {
            throw new ApiException(HttpStatus.FORBIDDEN, DISABLED_MESSAGE);
        }
        return toResponse(user);   // a NEW access token and a NEW refresh token (rotation)
    }

    public void logout(String rawRefreshToken) {
        refreshTokens.revoke(rawRefreshToken);
    }

    public UserResponse me(Long userId) {
        return UserResponse.from(findUser(userId, HttpStatus.NOT_FOUND));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = findUser(userId, HttpStatus.NOT_FOUND);
        if (!encoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        if (req.currentPassword().equals(req.newPassword())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "New password must be different from the current one");
        }
        user.setPasswordHash(encoder.encode(req.newPassword()));
        users.save(user);
        refreshTokens.revokeAll(userId);   // log the user out of every other session
    }


    @Transactional
    public UserResponse updateUpi(Long userId, String upiId) {
        User user = findUser(userId, HttpStatus.NOT_FOUND);
        if (user.getRole() != Role.INSTRUCTOR) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only instructors can set a UPI ID");
        }
        user.setUpiId(upiId.trim());
        return UserResponse.from(users.save(user));
    }

    private User findUser(Long userId, HttpStatus statusIfMissing) {
        return users.findById(userId)
                .orElseThrow(() -> new ApiException(statusIfMissing, "User not found"));
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(jwtService.generateToken(user), refreshTokens.issue(user.getId()),
                user.getId(), user.getName(), user.getEmail(), user.getRole().name());
    }
}
