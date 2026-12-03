package com.skillconnect.enrollment.service;

import com.skillconnect.enrollment.dto.AdminAnalytics;
import com.skillconnect.enrollment.dto.CourseEnrollmentStats;
import com.skillconnect.enrollment.dto.CourseStudentResponse;
import com.skillconnect.enrollment.dto.DailyRevenue;
import com.skillconnect.enrollment.dto.InstructorAnalytics;
import com.skillconnect.enrollment.dto.InstructorCoursePerformance;
import com.skillconnect.enrollment.dto.InstructorEarnings;
import com.skillconnect.enrollment.exception.ApiException;
import com.skillconnect.enrollment.model.EnrollmentStatus;
import com.skillconnect.enrollment.model.PaymentStatus;
import com.skillconnect.enrollment.repository.ChatMessageRepository;
import com.skillconnect.enrollment.repository.EnrollmentRepository;
import com.skillconnect.enrollment.repository.PaymentRepository;
import com.skillconnect.enrollment.repository.PayoutRepository;
import com.skillconnect.enrollment.repository.SubmissionRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.skillconnect.enrollment.service.EarningsCalculator.money;
import static com.skillconnect.enrollment.service.EarningsCalculator.nz;

/** Numbers for the admin and instructor dashboards. The UI polls these every few seconds to look "live". */
@Service
@Transactional(readOnly = true)
public class AnalyticsService {

    private static final int CHART_DAYS = 14;
    private static final int TOP_COURSES = 5;

    private final EnrollmentRepository enrollments;
    private final PaymentRepository payments;
    private final PayoutRepository payouts;
    private final ChatMessageRepository chat;
    private final SubmissionRepository submissions;
    private final EnrollmentService enrollmentService;
    private final EarningsCalculator earnings;

    public AnalyticsService(EnrollmentRepository enrollments, PaymentRepository payments, PayoutRepository payouts,
                            ChatMessageRepository chat, SubmissionRepository submissions,
                            EnrollmentService enrollmentService, EarningsCalculator earnings) {
        this.enrollments = enrollments;
        this.payments = payments;
        this.payouts = payouts;
        this.chat = chat;
        this.submissions = submissions;
        this.enrollmentService = enrollmentService;
        this.earnings = earnings;
    }

    // ------------------------------------------------------------------ admin

    public AdminAnalytics admin() {
        Object[] totals = payments.totals(PaymentStatus.SUCCESS).get(0);
        BigDecimal gross = money(totals[0]);
        BigDecimal commission = money(totals[1]);
        BigDecimal instructorShare = money(totals[2]);

        List<InstructorEarnings> perInstructor = earnings.forAllInstructors().stream()
                .sorted(Comparator.comparing(InstructorEarnings::earned).reversed()).toList();
        BigDecimal payableNow = perInstructor.stream().map(InstructorEarnings::payable)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        List<DailyRevenue> series = dailySeries(payments.paymentsSince(PaymentStatus.SUCCESS, startOfChart()));
        BigDecimal week = series.stream().filter(d -> !d.date().isBefore(weekAgo.toLocalDate()))
                .map(DailyRevenue::gross).reduce(BigDecimal.ZERO, BigDecimal::add);

        List<CourseEnrollmentStats> top = enrollmentService.stats().stream()
                .sorted(Comparator.comparing(CourseEnrollmentStats::revenue).reversed())
                .limit(TOP_COURSES).toList();

        return new AdminAnalytics(gross, commission, instructorShare, nz(payouts.totalPaidAll()), payableNow,
                nz(payments.sumAmount(PaymentStatus.REFUNDED)),
                enrollments.countByStatus(EnrollmentStatus.CONFIRMED),
                enrollments.countByStatus(EnrollmentStatus.PENDING_PAYMENT),
                enrollments.countByStatusAndEnrollmentDateAfter(EnrollmentStatus.CONFIRMED, weekAgo),
                week, series, top, perInstructor, LocalDateTime.now());
    }

    // ------------------------------------------------------------------ instructor

    public InstructorAnalytics instructor(Long instructorId) {
        InstructorEarnings money = earnings.forInstructor(instructorId);

        // enrollments per course and status
        Map<Long, String> titles = new LinkedHashMap<>();
        Map<Long, Map<EnrollmentStatus, Long>> counts = new LinkedHashMap<>();
        for (Object[] row : enrollments.countByCourseAndStatusForInstructor(instructorId)) {
            Long courseId = (Long) row[0];
            titles.put(courseId, (String) row[1]);
            counts.computeIfAbsent(courseId, id -> new EnumMap<>(EnrollmentStatus.class))
                    .put((EnrollmentStatus) row[2], (Long) row[3]);
        }
        Map<Long, BigDecimal[]> moneyByCourse = new HashMap<>();   // [gross, earned]
        for (Object[] row : payments.earningsByCourse(instructorId, PaymentStatus.SUCCESS)) {
            moneyByCourse.put((Long) row[0], new BigDecimal[]{money(row[2]), money(row[3])});
        }
        Map<Long, Long> doubts = new HashMap<>();
        for (Object[] row : chat.unreadForInstructor(instructorId)) {
            doubts.merge((Long) row[0], (Long) row[2], Long::sum);
        }
        Map<Long, Long> ungraded = new HashMap<>();
        for (Object[] row : submissions.ungradedByCourse(instructorId)) {
            ungraded.put((Long) row[0], (Long) row[1]);
        }

        List<InstructorCoursePerformance> courses = new ArrayList<>();
        for (Map.Entry<Long, Map<EnrollmentStatus, Long>> entry : counts.entrySet()) {
            Long id = entry.getKey();
            Map<EnrollmentStatus, Long> c = entry.getValue();
            BigDecimal[] m = moneyByCourse.getOrDefault(id, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            courses.add(new InstructorCoursePerformance(id, titles.get(id),
                    c.getOrDefault(EnrollmentStatus.CONFIRMED, 0L),
                    c.getOrDefault(EnrollmentStatus.PENDING_PAYMENT, 0L),
                    c.getOrDefault(EnrollmentStatus.CANCELLED, 0L),
                    m[0], m[1], doubts.getOrDefault(id, 0L), ungraded.getOrDefault(id, 0L)));
        }

        long students = courses.stream().mapToLong(InstructorCoursePerformance::confirmed).sum();
        return new InstructorAnalytics(instructorId, students,
                enrollments.countByInstructorIdAndStatusAndEnrollmentDateAfter(
                        instructorId, EnrollmentStatus.CONFIRMED, LocalDateTime.now().minusDays(7)),
                money.gross(), money.earned(), money.paidOut(), money.lockedInRefundWindow(), money.payable(),
                doubts.values().stream().mapToLong(Long::longValue).sum(),
                ungraded.values().stream().mapToLong(Long::longValue).sum(),
                courses, dailySeries(payments.paymentsSinceForInstructor(instructorId, PaymentStatus.SUCCESS, startOfChart())),
                LocalDateTime.now());
    }

    /** Confirmed students of one course. Only the course's instructor can see them (admins pass instructorId). */
    public List<CourseStudentResponse> students(Long courseId, Long instructorId) {
        if (!enrollments.existsByCourseIdAndInstructorId(courseId, instructorId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "No students found for this course");
        }
        return enrollments.findByCourseIdAndInstructorIdAndStatusOrderByEnrollmentDateDesc(
                        courseId, instructorId, EnrollmentStatus.CONFIRMED).stream()
                .map(e -> new CourseStudentResponse(e.getStudentId(), e.getStudentName(), e.getId(),
                        e.getEnrollmentDate(), e.getStatus().name()))
                .toList();
    }

    // ------------------------------------------------------------------ helpers

    private LocalDateTime startOfChart() {
        return LocalDate.now().minusDays(CHART_DAYS - 1L).atStartOfDay();
    }

    /** Groups [createdAt, amount, commission, share] rows into one point per day, with empty days as zeros. */
    private List<DailyRevenue> dailySeries(List<Object[]> rows) {
        Map<LocalDate, BigDecimal[]> perDay = new HashMap<>();   // [gross, commission, share, sales]
        for (Object[] r : rows) {
            LocalDate day = ((LocalDateTime) r[0]).toLocalDate();
            BigDecimal[] acc = perDay.computeIfAbsent(day,
                    d -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            acc[0] = acc[0].add(money(r[1]));
            acc[1] = acc[1].add(money(r[2]));
            acc[2] = acc[2].add(money(r[3]));
            acc[3] = acc[3].add(BigDecimal.ONE);
        }
        List<DailyRevenue> series = new ArrayList<>();
        LocalDate first = LocalDate.now().minusDays(CHART_DAYS - 1L);
        for (int i = 0; i < CHART_DAYS; i++) {
            LocalDate d = first.plusDays(i);
            BigDecimal[] acc = perDay.getOrDefault(d,
                    new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
            series.add(new DailyRevenue(d, acc[3].longValue(), acc[0], acc[1], acc[2]));
        }
        return series;
    }
}
