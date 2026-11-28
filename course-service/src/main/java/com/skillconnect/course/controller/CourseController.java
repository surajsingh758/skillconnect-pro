package com.skillconnect.course.controller;

import com.skillconnect.course.dto.CourseRequest;
import com.skillconnect.course.dto.CourseResponse;
import com.skillconnect.course.dto.CourseStatusRequest;
import com.skillconnect.course.dto.PageResponse;
import com.skillconnect.course.model.CourseStatus;
import com.skillconnect.course.service.CourseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/courses")
public class CourseController {

    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    // GET /api/courses?keyword=spring&category=Backend&minFee=0&maxFee=1000&page=0&size=10&sort=fee&direction=asc
    // Admins can also add &status=DRAFT|PUBLISHED|ARCHIVED. For everyone else only PUBLISHED courses are returned.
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
                                               Authentication authentication) {
        return service.search(keyword, category, minFee, maxFee, status,
                isAdmin(authentication), page, size, sort, direction);
    }

    // For filter dropdowns in the UI
    @GetMapping("/categories")
    public List<String> categories() {
        return service.categories();
    }

    @GetMapping("/{id}")
    public CourseResponse getById(@PathVariable Long id, Authentication authentication) {
        return service.getById(id, isAdmin(authentication));
    }

    @PostMapping
    public ResponseEntity<CourseResponse> create(@Valid @RequestBody CourseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @PutMapping("/{id}")
    public CourseResponse update(@PathVariable Long id, @Valid @RequestBody CourseRequest request) {
        return service.update(id, request);
    }

    // Publish, archive or restore a course
    @PatchMapping("/{id}/status")
    public CourseResponse changeStatus(@PathVariable Long id, @Valid @RequestBody CourseStatusRequest request) {
        return service.changeStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    private static boolean isAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
}