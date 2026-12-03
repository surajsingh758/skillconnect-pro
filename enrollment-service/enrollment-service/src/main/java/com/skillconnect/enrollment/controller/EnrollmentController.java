package com.skillconnect.enrollment.controller;

import com.skillconnect.enrollment.dto.CourseEnrollmentStats;
import com.skillconnect.enrollment.dto.EnrollmentRequest;
import com.skillconnect.enrollment.dto.EnrollmentResponse;
import com.skillconnect.enrollment.dto.PageResponse;
import com.skillconnect.enrollment.dto.PayRequest;
import com.skillconnect.enrollment.model.EnrollmentStatus;
import com.skillconnect.enrollment.security.AuthUser;
import com.skillconnect.enrollment.service.EnrollmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class EnrollmentController {

    private final EnrollmentService service;

    public EnrollmentController(EnrollmentService service) {
        this.service = service;
    }

    // STUDENT: enroll in a course
    @PostMapping("/api/enrollments")
    public ResponseEntity<EnrollmentResponse> enroll(@AuthenticationPrincipal AuthUser user,
                                                     @Valid @RequestBody EnrollmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.enroll(user, request.courseId()));
    }

    // Any logged-in user: "My Enrollments" (studentId comes from the JWT, never from the request)
    @GetMapping("/api/enrollments/my")
    public List<EnrollmentResponse> myEnrollments(@AuthenticationPrincipal AuthUser user) {
        return service.myEnrollments(user);
    }

    // STUDENT: cancel their own enrollment (refund rules apply)
    @PostMapping("/api/enrollments/{id}/cancel")
    public EnrollmentResponse cancel(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.cancel(user, id);
    }

    // ADMIN: GET /api/enrollments?courseId=1&status=CONFIRMED&studentId=5&page=0&size=10
    @GetMapping("/api/enrollments")
    public PageResponse<EnrollmentResponse> adminList(@RequestParam(required = false) Long courseId,
                                                      @RequestParam(required = false) EnrollmentStatus status,
                                                      @RequestParam(required = false) Long studentId,
                                                      @RequestParam(defaultValue = "0") int page,
                                                      @RequestParam(defaultValue = "10") int size) {
        return service.adminSearch(courseId, status, studentId, page, size);
    }

    // ADMIN: per-course counts and revenue
    @GetMapping("/api/enrollments/stats")
    public List<CourseEnrollmentStats> stats() {
        return service.stats();
    }

    // STUDENT: pay for a PENDING_PAYMENT enrollment
    @PostMapping("/api/payments/{enrollmentId}/pay")
    public EnrollmentResponse pay(@AuthenticationPrincipal AuthUser user,
                                  @PathVariable Long enrollmentId,
                                  @RequestBody(required = false) PayRequest request) {
        return service.pay(user, enrollmentId, request == null ? new PayRequest("UPI", false) : request);
    }
}