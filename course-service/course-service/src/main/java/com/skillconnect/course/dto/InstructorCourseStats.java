package com.skillconnect.course.dto;

import java.util.List;

public record InstructorCourseStats(long totalCourses, long publishedCourses, long pendingReviewCourses,
                                    long totalViews, long viewsLast7Days,
                                    List<CourseViewStats> courses, List<DailyCount> viewsByDay) {
}
