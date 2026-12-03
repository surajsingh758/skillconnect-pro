package com.skillconnect.enrollment.controller;

import com.skillconnect.enrollment.dto.AdminAnalytics;
import com.skillconnect.enrollment.dto.CourseStudentResponse;
import com.skillconnect.enrollment.dto.InstructorAnalytics;
import com.skillconnect.enrollment.dto.MyPayouts;
import com.skillconnect.enrollment.dto.PayoutRequest;
import com.skillconnect.enrollment.dto.PayoutResponse;
import com.skillconnect.enrollment.security.AuthUser;
import com.skillconnect.enrollment.service.AnalyticsService;
import com.skillconnect.enrollment.service.PayoutService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class AnalyticsController {

    private final AnalyticsService analytics;
    private final PayoutService payouts;

    public AnalyticsController(AnalyticsService analytics, PayoutService payouts) {
        this.analytics = analytics;
        this.payouts = payouts;
    }

    // ADMIN: platform earnings, commission, payouts, revenue chart, top courses, per-instructor balances
    @GetMapping("/api/analytics/admin")
    public AdminAnalytics admin() {
        return analytics.admin();
    }

    // INSTRUCTOR: own earnings and per-course numbers. An admin can add ?instructorId= to view one instructor.
    @GetMapping("/api/analytics/instructor")
    public InstructorAnalytics instructor(@RequestParam(required = false) Long instructorId,
                                          @AuthenticationPrincipal AuthUser user) {
        return analytics.instructor(resolveInstructor(user, instructorId));
    }

    // INSTRUCTOR: who is enrolled in one of my courses
    @GetMapping("/api/analytics/instructor/courses/{courseId}/students")
    public List<CourseStudentResponse> students(@PathVariable Long courseId,
                                                @RequestParam(required = false) Long instructorId,
                                                @AuthenticationPrincipal AuthUser user) {
        return analytics.students(courseId, resolveInstructor(user, instructorId));
    }

    // INSTRUCTOR: my balance and payout history
    @GetMapping("/api/payouts/my")
    public MyPayouts myPayouts(@AuthenticationPrincipal AuthUser user) {
        return payouts.mine(user.userId());
    }

    // ADMIN: payout history (all, or one instructor with ?instructorId=)
    @GetMapping("/api/admin/payouts")
    public List<PayoutResponse> listPayouts(@RequestParam(required = false) Long instructorId) {
        return payouts.list(instructorId);
    }

    // ADMIN: "Mark as paid" after sending the money by UPI
    @PostMapping("/api/admin/payouts")
    public ResponseEntity<PayoutResponse> markPaid(@AuthenticationPrincipal AuthUser admin,
                                                   @Valid @RequestBody PayoutRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(payouts.markPaid(admin, request));
    }

    private static Long resolveInstructor(AuthUser user, Long requested) {
        return user.isAdmin() && requested != null ? requested : user.userId();
    }
}
