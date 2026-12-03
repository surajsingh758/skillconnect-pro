package com.skillconnect.auth.dto;

public record UserStats(long totalUsers, long students, long instructors, long admins,
                        long trustedInstructors, long disabledUsers) {
}
