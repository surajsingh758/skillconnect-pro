package com.skillconnect.course.dto;

import java.util.List;
import java.util.Map;

public record AdminCourseStats(long totalCourses, long liveCourses, long pendingReview,
                               Map<String, Long> byStatus, long totalViews, long viewsLast7Days,
                               List<CourseViewStats> topCourses, List<DailyCount> viewsByDay) {
}
