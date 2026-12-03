package com.skillconnect.auth.controller;

import com.skillconnect.auth.dto.AuthResponse;
import com.skillconnect.auth.dto.ChangePasswordRequest;
import com.skillconnect.auth.dto.LoginRequest;
import com.skillconnect.auth.dto.RefreshRequest;
import com.skillconnect.auth.dto.RegisterRequest;
import com.skillconnect.auth.dto.UpiRequest;
import com.skillconnect.auth.dto.UserResponse;
import com.skillconnect.auth.security.AuthUser;
import com.skillconnect.auth.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshRequest request) {
        return ResponseEntity.ok(authService.refresh(request.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
        authService.logout(request.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal AuthUser user) {
        return authService.me(user.userId());
    }

    @PostMapping("/change-password")
    public ResponseEntity<Void> changePassword(@AuthenticationPrincipal AuthUser user,
                                               @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(user.userId(), request);
        return ResponseEntity.noContent().build();
    }

    // INSTRUCTOR: where the platform sends their payouts
    @PatchMapping("/me/upi")
    public UserResponse updateUpi(@AuthenticationPrincipal AuthUser user,
                                  @Valid @RequestBody UpiRequest request) {
        return authService.updateUpi(user.userId(), request.upiId());
    }
}
