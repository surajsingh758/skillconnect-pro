package com.skillconnect.course.controller;

import com.skillconnect.course.dto.AdminCourseStats;
import com.skillconnect.course.dto.CourseRequest;
import com.skillconnect.course.dto.CourseResponse;
import com.skillconnect.course.dto.CourseStatusRequest;
import com.skillconnect.course.dto.InstructorCourseStats;
import com.skillconnect.course.dto.PageResponse;
import com.skillconnect.course.model.CourseStatus;
import com.skillconnect.course.security.AuthUser;
import com.skillconnect.course.service.CourseAnalyticsService;
import com.skillconnect.course.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService service;
    private final CourseAnalyticsService analytics;

    public CourseController(CourseService service, CourseAnalyticsService analytics) {
        this.service = service;
        this.analytics = analytics;
    }

    // GET /api/courses?keyword=spring&category=Backend&minFee=0&maxFee=1000&page=0&size=10&sort=fee&direction=asc
    // Admins can also add &status=DRAFT|PENDING_REVIEW|PUBLISHED|ARCHIVED. For everyone else only PUBLISHED is returned.
    @GetMapping
    public PageResponse<CourseResponse> search(@RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) String category,
                                               @RequestParam(required = false) BigDecimal minFee,
                                               @RequestParam(required = false) BigDecimal maxFee,
                                               @RequestParam(required = false) CourseStatus status,
                                               @RequestParam(defaultValue = "0") int page,
                                               @RequestParam(defaultValue = "10") int size,
                                               @RequestParam(defaultValue = "id") String sort,
                                               @RequestParam(defaultValue = "desc") String direction,
                                               @AuthenticationPrincipal AuthUser user) {
        return service.search(keyword, category, minFee, maxFee, status,
                user != null && user.isAdmin(), page, size, sort, direction);
    }

    // For filter dropdowns in the UI
    @GetMapping("/categories")
    public List<String> categories() {
        return service.categories();
    }

    // INSTRUCTOR: my courses in every status. GET /api/courses/mine?status=PENDING_REVIEW
    @GetMapping("/mine")
    public PageResponse<CourseResponse> mine(@RequestParam(required = false) CourseStatus status,
                                             @RequestParam(defaultValue = "0") int page,
                                             @RequestParam(defaultValue = "10") int size,
                                             @AuthenticationPrincipal AuthUser user) {
        return service.mine(user, status, page, size);
    }

    // INSTRUCTOR: views per course. An admin can pass ?ownerId= to look at one instructor.
    @GetMapping("/stats/instructor")
    public InstructorCourseStats instructorStats(@RequestParam(required = false) Long ownerId,
                                                 @AuthenticationPrincipal AuthUser user) {
        Long id = user.isAdmin() && ownerId != null ? ownerId : user.userId();
        return analytics.forInstructor(id);
    }

    // ADMIN: platform-wide course and view numbers
    @GetMapping("/stats/admin")
    public AdminCourseStats adminStats() {
        return analytics.forAdmin();
    }

    @GetMapping("/{id}")
    public CourseResponse getById(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        return service.getById(id, user);
    }

    // The course page calls this once when it opens. Works with or without a token.
    @PostMapping("/{id}/view")
    public ResponseEntity<Void> recordView(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        service.recordView(id, user);
        return ResponseEntity.noContent().build();
    }

    @PostMapping
    public ResponseEntity<CourseResponse> create(@Valid @RequestBody CourseRequest request,
                                                 @AuthenticationPrincipal AuthUser user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request, user));
    }

    @PutMapping("/{id}")
    public CourseResponse update(@PathVariable Long id, @Valid @RequestBody CourseRequest request,
                                 @AuthenticationPrincipal AuthUser user) {
        return service.update(id, request, user);
    }

    // Publish, archive, restore (and for admins: approve / reject a PENDING_REVIEW course)
    @PatchMapping("/{id}/status")
    public CourseResponse changeStatus(@PathVariable Long id, @Valid @RequestBody CourseStatusRequest request,
                                       @AuthenticationPrincipal AuthUser user) {
        return service.changeStatus(id, request.status(), user);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, @AuthenticationPrincipal AuthUser user) {
        service.delete(id, user);
        return ResponseEntity.noContent().build();
    }
}
