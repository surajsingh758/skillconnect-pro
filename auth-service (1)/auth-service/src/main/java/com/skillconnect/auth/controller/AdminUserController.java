package com.skillconnect.auth.controller;

import com.skillconnect.auth.dto.PageResponse;
import com.skillconnect.auth.dto.RoleUpdateRequest;
import com.skillconnect.auth.dto.StatusUpdateRequest;
import com.skillconnect.auth.dto.TrustedRequest;
import com.skillconnect.auth.dto.UserStats;
import com.skillconnect.auth.dto.UserResponse;
import com.skillconnect.auth.security.AuthUser;
import com.skillconnect.auth.service.AdminUserService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService service;

    public AdminUserController(AdminUserService service) {
        this.service = service;
    }

    // GET /api/admin/users?keyword=ann&page=0&size=10
    @GetMapping
    public PageResponse<UserResponse> list(@RequestParam(defaultValue = "") String keyword,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        return service.list(keyword, page, size);
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeRole(@AuthenticationPrincipal AuthUser admin, @PathVariable Long id,
                                   @Valid @RequestBody RoleUpdateRequest request) {
        return service.changeRole(admin.userId(), id, request.role());
    }

    @PatchMapping("/{id}/status")
    public UserResponse setStatus(@AuthenticationPrincipal AuthUser admin, @PathVariable Long id,
                                  @Valid @RequestBody StatusUpdateRequest request) {
        return service.setEnabled(admin.userId(), id, request.enabled());
    }

    // Trusted instructors can publish courses without admin review
    @PatchMapping("/{id}/trusted")
    public UserResponse setTrusted(@PathVariable Long id, @Valid @RequestBody TrustedRequest request) {
        return service.setTrusted(id, request.trusted());
    }

    // Dashboard counters: users by role, trusted instructors, disabled accounts
    @GetMapping("/stats")
    public UserStats stats() {
        return service.stats();
    }
}
