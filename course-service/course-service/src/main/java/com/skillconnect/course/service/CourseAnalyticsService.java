package com.skillconnect.course.service;

import com.skillconnect.course.dto.AdminCourseStats;
import com.skillconnect.course.dto.CourseViewStats;
import com.skillconnect.course.dto.DailyCount;
import com.skillconnect.course.dto.InstructorCourseStats;
import com.skillconnect.course.model.Course;
import com.skillconnect.course.model.CourseStatus;
import com.skillconnect.course.repository.CourseRepository;
import com.skillconnect.course.repository.CourseViewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@Service
@Transactional(readOnly = true)
public class CourseAnalyticsService {

    private static final int CHART_DAYS = 14;
    private static final int TOP_COURSES = 5;

    private final CourseRepository courses;
    private final CourseViewRepository views;

    public CourseAnalyticsService(CourseRepository courses, CourseViewRepository views) {
        this.courses = courses;
        this.views = views;
    }

    /** Views and interaction for one instructor's courses. */
    public InstructorCourseStats forInstructor(Long ownerId) {
        List<Course> owned = courses.findByOwnerIdOrderByIdDesc(ownerId);
        List<CourseViewStats> rows = statsFor(owned);
        long published = owned.stream().filter(c -> c.getStatus() == CourseStatus.PUBLISHED).count();
        long pending = owned.stream().filter(c -> c.getStatus() == CourseStatus.PENDING_REVIEW).count();
        return new InstructorCourseStats(owned.size(), published, pending,
                rows.stream().mapToLong(CourseViewStats::totalViews).sum(),
                rows.stream().mapToLong(CourseViewStats::viewsLast7Days).sum(),
                rows, viewsByDay(ids(owned)));
    }

    /** Platform-wide course numbers for the admin dashboard. */
    public AdminCourseStats forAdmin() {
        List<Course> all = courses.findAll();
        Map<CourseStatus, Long> counts = new EnumMap<>(CourseStatus.class);
        for (CourseStatus s : CourseStatus.values()) {
            counts.put(s, 0L);
        }
        all.forEach(c -> counts.merge(c.getStatus(), 1L, Long::sum));
        Map<String, Long> byStatus = new TreeMap<>();
        counts.forEach((k, v) -> byStatus.put(k.name(), v));

        List<CourseViewStats> rows = statsFor(all);
        List<CourseViewStats> top = rows.stream()
                .sorted(Comparator.comparingLong(CourseViewStats::totalViews).reversed())
                .limit(TOP_COURSES).toList();
        return new AdminCourseStats(all.size(), counts.get(CourseStatus.PUBLISHED),
                counts.get(CourseStatus.PENDING_REVIEW), byStatus,
                rows.stream().mapToLong(CourseViewStats::totalViews).sum(),
                rows.stream().mapToLong(CourseViewStats::viewsLast7Days).sum(),
                top, viewsByDay(ids(all)));
    }

    // ------------------------------------------------------------------ helpers

    private List<CourseViewStats> statsFor(List<Course> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> ids = ids(list);
        Map<Long, Long> total = toMap(views.totalViews(ids));
        Map<Long, Long> unique = toMap(views.uniqueViewers(ids));
        Map<Long, Long> week = toMap(views.viewsSince(ids, Instant.now().minus(7, ChronoUnit.DAYS)));
        List<CourseViewStats> rows = new ArrayList<>();
        for (Course c : list) {
            rows.add(new CourseViewStats(c.getId(), c.getTitle(), c.getStatus().name(),
                    total.getOrDefault(c.getId(), 0L), unique.getOrDefault(c.getId(), 0L),
                    week.getOrDefault(c.getId(), 0L)));
        }
        return rows;
    }

    private List<DailyCount> viewsByDay(List<Long> ids) {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate first = today.minusDays(CHART_DAYS - 1L);
        Map<LocalDate, Long> perDay = new HashMap<>();
        if (!ids.isEmpty()) {
            Instant since = first.atStartOfDay(ZoneOffset.UTC).toInstant();
            for (Instant t : views.viewTimesSince(ids, since)) {
                perDay.merge(t.atZone(ZoneOffset.UTC).toLocalDate(), 1L, Long::sum);
            }
        }
        List<DailyCount> series = new ArrayList<>();
        for (int i = 0; i < CHART_DAYS; i++) {
            LocalDate d = first.plusDays(i);
            series.add(new DailyCount(d, perDay.getOrDefault(d, 0L)));
        }
        return series;
    }

    private static List<Long> ids(List<Course> list) {
        return list.stream().map(Course::getId).toList();
    }

    private static Map<Long, Long> toMap(List<Object[]> rows) {
        Map<Long, Long> map = new HashMap<>();
        for (Object[] row : rows) {
            map.put((Long) row[0], ((Number) row[1]).longValue());
        }
        return map;
    }
}
