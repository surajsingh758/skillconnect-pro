package com.skillconnect.auth.service;

import com.skillconnect.auth.dto.PageResponse;
import com.skillconnect.auth.dto.UserResponse;
import com.skillconnect.auth.dto.UserStats;
import com.skillconnect.auth.exception.ApiException;
import com.skillconnect.auth.model.Role;
import com.skillconnect.auth.model.User;
import com.skillconnect.auth.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminUserService {

    private final UserRepository users;
    private final RefreshTokenService refreshTokens;

    public AdminUserService(UserRepository users, RefreshTokenService refreshTokens) {
        this.users = users;
        this.refreshTokens = refreshTokens;
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(String keyword, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);       // never return more than 50 rows
        String k = keyword == null ? "" : keyword.trim();     // "" matches everyone

        Page<User> result = users.search(k, PageRequest.of(safePage, safeSize, Sort.by("id")));
        return new PageResponse<>(
                result.getContent().stream().map(UserResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public UserResponse changeRole(Long adminId, Long targetId, Role role) {
        if (adminId.equals(targetId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot change your own role");
        }
        User user = find(targetId);
        user.setRole(role);
        if (role != Role.INSTRUCTOR) {
            user.setTrusted(false);   // "trusted" only makes sense for instructors
        }
        return UserResponse.from(users.save(user));
    }

    @Transactional
    public UserResponse setTrusted(Long targetId, boolean trusted) {
        User user = find(targetId);
        if (user.getRole() != Role.INSTRUCTOR) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only instructors can be marked trusted");
        }
        user.setTrusted(trusted);
        return UserResponse.from(users.save(user));
    }

    @Transactional(readOnly = true)
    public UserStats stats() {
        return new UserStats(users.count(), users.countByRole(Role.STUDENT), users.countByRole(Role.INSTRUCTOR),
                users.countByRole(Role.ADMIN), users.countByRoleAndTrusted(Role.INSTRUCTOR, true),
                users.countByEnabled(false));
    }

    @Transactional
    public UserResponse setEnabled(Long adminId, Long targetId, boolean enabled) {
        if (adminId.equals(targetId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot disable your own account");
        }
        User user = find(targetId);
        user.setEnabled(enabled);
        users.save(user);
        if (!enabled) {
            refreshTokens.revokeAll(targetId);   // end all of their sessions
        }
        return UserResponse.from(user);
    }

    private User find(Long id) {
        return users.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
