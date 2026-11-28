package com.skillconnect.course.service;

import com.skillconnect.course.dto.CourseRequest;
import com.skillconnect.course.dto.CourseResponse;
import com.skillconnect.course.dto.PageResponse;
import com.skillconnect.course.exception.BadRequestException;
import com.skillconnect.course.exception.ConflictException;
import com.skillconnect.course.exception.ResourceNotFoundException;
import com.skillconnect.course.model.Course;
import com.skillconnect.course.model.CourseStatus;
import com.skillconnect.course.repository.CourseRepository;
import com.skillconnect.course.repository.CourseSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class CourseService {

    // Only these fields can be sorted on. Anything else is rejected, never passed to the database.
    private static final List<String> SORTABLE = List.of("id", "title", "fee", "category", "createdAt");

    // Allowed status changes
    private static final Map<CourseStatus, Set<CourseStatus>> ALLOWED = Map.of(
            CourseStatus.DRAFT, Set.of(CourseStatus.PUBLISHED, CourseStatus.ARCHIVED),
            CourseStatus.PUBLISHED, Set.of(CourseStatus.ARCHIVED),
            CourseStatus.ARCHIVED, Set.of(CourseStatus.PUBLISHED));

    private final CourseRepository repository;

    public CourseService(CourseRepository repository) {
        this.repository = repository;
    }

    /** Non-admins only ever see PUBLISHED courses. Admins see everything and can filter by status. */
    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> search(String keyword, String category,
                                               BigDecimal minFee, BigDecimal maxFee,
                                               CourseStatus status, boolean admin,
                                               int page, int size, String sort, String direction) {
        if (!SORTABLE.contains(sort)) {
            throw new BadRequestException("Cannot sort by '" + sort + "'. Allowed: " + String.join(", ", SORTABLE));
        }
        Sort.Direction dir;
        try {
            dir = Sort.Direction.valueOf(direction.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("direction must be 'asc' or 'desc'");
        }
        if (minFee != null && maxFee != null && minFee.compareTo(maxFee) > 0) {
            throw new BadRequestException("minFee cannot be greater than maxFee");
        }

        Sort order = Sort.by(dir, sort);
        if (!sort.equals("id")) {
            order = order.and(Sort.by(Sort.Direction.ASC, "id"));   // tie-breaker keeps paging stable
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), order);

        CourseStatus effectiveStatus = admin ? status : CourseStatus.PUBLISHED;
        Page<Course> result = repository.findAll(
                CourseSpecifications.filter(keyword, category, minFee, maxFee, effectiveStatus), pageable);

        return new PageResponse<>(
                result.getContent().stream().map(CourseResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<String> categories() {
        return repository.findDistinctCategories(CourseStatus.PUBLISHED);
    }

    @Transactional(readOnly = true)
    public CourseResponse getById(Long id, boolean admin) {
        Course course = find(id);
        if (!admin && course.getStatus() != CourseStatus.PUBLISHED) {
            // 404, not 403: do not reveal that an unpublished course exists
            throw new ResourceNotFoundException("Course not found with id " + id);
        }
        return CourseResponse.from(course);
    }

    public CourseResponse create(CourseRequest req) {
        Course course = new Course();          // starts as DRAFT
        apply(course, req);
        return CourseResponse.from(repository.save(course));
    }

    public CourseResponse update(Long id, CourseRequest req) {
        Course course = find(id);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ConflictException("Archived courses cannot be edited. Restore the course first");
        }
        apply(course, req);
        return CourseResponse.from(repository.save(course));
    }

    public CourseResponse changeStatus(Long id, CourseStatus newStatus) {
        Course course = find(id);
        CourseStatus current = course.getStatus();
        if (!ALLOWED.getOrDefault(current, Set.of()).contains(newStatus)) {
            throw new ConflictException("Cannot change status from " + current + " to " + newStatus);
        }
        course.setStatus(newStatus);
        return CourseResponse.from(repository.save(course));
    }

    public void delete(Long id) {
        Course course = find(id);
        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException(
                    "Only DRAFT courses can be deleted. Archive this course instead, so existing enrollments stay valid");
        }
        repository.delete(course);
    }

    private Course find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));
    }

    private void apply(Course course, CourseRequest req) {
        course.setTitle(req.title().trim());
        course.setDescription(req.description());
        course.setCategory(req.category().trim());
        course.setDuration(req.duration());
        course.setTrainer(req.trainer());
        course.setFee(req.fee());
    }
}