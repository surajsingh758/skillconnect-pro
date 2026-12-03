package com.skillconnect.course.dto;

/** Views for one course. uniqueViewers counts logged-in viewers only. */
public record CourseViewStats(Long courseId, String title, String status,
                              long totalViews, long uniqueViewers, long viewsLast7Days) {
}
