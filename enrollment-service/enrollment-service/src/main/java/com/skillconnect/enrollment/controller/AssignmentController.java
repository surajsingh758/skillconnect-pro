package com.skillconnect.enrollment.controller;

import com.skillconnect.enrollment.dto.AssignmentRequest;
import com.skillconnect.enrollment.dto.AssignmentResponse;
import com.skillconnect.enrollment.dto.GradeRequest;
import com.skillconnect.enrollment.dto.SubmissionResponse;
import com.skillconnect.enrollment.dto.SubmitRequest;
import com.skillconnect.enrollment.security.AuthUser;
import com.skillconnect.enrollment.service.AssignmentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/assignments")
public class AssignmentController {

    private final AssignmentService service;

    public AssignmentController(AssignmentService service) {
        this.service = service;
    }

    // INSTRUCTOR: create an assignment for one of my courses
    @PostMapping
    public ResponseEntity<AssignmentResponse> create(@AuthenticationPrincipal AuthUser user,
                                                     @Valid @RequestBody AssignmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(user, request));
    }

    // STUDENT: every assignment of my enrolled courses, with my submission and marks
    @GetMapping("/my")
    public List<AssignmentResponse> mine(@AuthenticationPrincipal AuthUser user) {
        return service.mine(user);
    }

    // Enrolled student, the course instructor or an admin
    @GetMapping("/course/{courseId}")
    public List<AssignmentResponse> forCourse(@AuthenticationPrincipal AuthUser user, @PathVariable Long courseId) {
        return service.forCourse(user, courseId);
    }

    // STUDENT: submit (or resubmit until graded)
    @PostMapping("/{id}/submit")
    public ResponseEntity<SubmissionResponse> submit(@AuthenticationPrincipal AuthUser user, @PathVariable Long id,
                                                     @Valid @RequestBody SubmitRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.submit(user, id, request.content()));
    }

    // INSTRUCTOR (owner) or ADMIN: all submissions of an assignment
    @GetMapping("/{id}/submissions")
    public List<SubmissionResponse> submissions(@AuthenticationPrincipal AuthUser user, @PathVariable Long id) {
        return service.submissionsOf(user, id);
    }

    // INSTRUCTOR: give marks and feedback
    @PatchMapping("/submissions/{submissionId}/grade")
    public SubmissionResponse grade(@AuthenticationPrincipal AuthUser user, @PathVariable Long submissionId,
                                    @Valid @RequestBody GradeRequest request) {
        return service.grade(user, submissionId, request);
    }
}
