package com.skillconnect.course.service;

import com.skillconnect.course.dto.CourseRequest;
import com.skillconnect.course.dto.CourseResponse;
import com.skillconnect.course.dto.PageResponse;
import com.skillconnect.course.exception.BadRequestException;
import com.skillconnect.course.exception.ConflictException;
import com.skillconnect.course.exception.ForbiddenException;
import com.skillconnect.course.exception.ResourceNotFoundException;
import com.skillconnect.course.model.Course;
import com.skillconnect.course.model.CourseStatus;
import com.skillconnect.course.model.CourseView;
import com.skillconnect.course.repository.CourseRepository;
import com.skillconnect.course.repository.CourseSpecifications;
import com.skillconnect.course.repository.CourseViewRepository;
import com.skillconnect.course.security.AuthUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class CourseService {

    // Only these fields can be sorted on. Anything else is rejected, never passed to the database.
    private static final List<String> SORTABLE = List.of("id", "title", "fee", "category", "createdAt");

    // A logged-in viewer is counted at most once per course in this window
    private static final Duration VIEW_DEDUPE_WINDOW = Duration.ofMinutes(30);

    // Allowed status changes
    private static final Map<CourseStatus, Set<CourseStatus>> ALLOWED = Map.of(
            CourseStatus.DRAFT, Set.of(CourseStatus.PUBLISHED, CourseStatus.PENDING_REVIEW, CourseStatus.ARCHIVED),
            CourseStatus.PENDING_REVIEW, Set.of(CourseStatus.PUBLISHED, CourseStatus.DRAFT, CourseStatus.ARCHIVED),
            CourseStatus.PUBLISHED, Set.of(CourseStatus.ARCHIVED),
            CourseStatus.ARCHIVED, Set.of(CourseStatus.PUBLISHED));

    private final CourseRepository repository;
    private final CourseViewRepository views;

    public CourseService(CourseRepository repository, CourseViewRepository views) {
        this.repository = repository;
        this.views = views;
    }

    /** Non-admins only ever see PUBLISHED courses. Admins see everything and can filter by status. */
    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> search(String keyword, String category,
                                               BigDecimal minFee, BigDecimal maxFee,
                                               CourseStatus status, boolean admin,
                                               int page, int size, String sort, String direction) {
        Pageable pageable = pageable(page, size, sort, direction);
        if (minFee != null && maxFee != null && minFee.compareTo(maxFee) > 0) {
            throw new BadRequestException("minFee cannot be greater than maxFee");
        }
        CourseStatus effectiveStatus = admin ? status : CourseStatus.PUBLISHED;
        Page<Course> result = repository.findAll(
                CourseSpecifications.filter(keyword, category, minFee, maxFee, effectiveStatus), pageable);
        return toPage(result);
    }

    /** The instructor's own courses in every status (optionally filtered by status). */
    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> mine(AuthUser user, CourseStatus status, int page, int size) {
        Specification<Course> spec = CourseSpecifications.filter(null, null, null, null, status)
                .and((root, query, cb) -> cb.equal(root.<Long>get("ownerId"), user.userId()));
        Page<Course> result = repository.findAll(spec, pageable(page, size, "id", "desc"));
        return toPage(result);
    }

    @Transactional(readOnly = true)
    public List<String> categories() {
        return repository.findDistinctCategories(CourseStatus.PUBLISHED);
    }

    /** Everyone sees PUBLISHED courses. Admins and the owning instructor also see the other statuses. */
    @Transactional(readOnly = true)
    public CourseResponse getById(Long id, AuthUser user) {
        Course course = find(id);
        if (course.getStatus() != CourseStatus.PUBLISHED && !canManage(course, user)) {
            // 404, not 403: do not reveal that an unpublished course exists
            throw new ResourceNotFoundException("Course not found with id " + id);
        }
        return CourseResponse.from(course);
    }

    public CourseResponse create(CourseRequest req, AuthUser user) {
        Course course = new Course();          // starts as DRAFT
        apply(course, req);
        if (user.isInstructor()) {
            course.setOwnerId(user.userId());  // admin-created courses belong to the platform (no owner)
            if (isBlank(course.getTrainer()) && !isBlank(user.name())) {
                course.setTrainer(user.name());
            }
        }
        return CourseResponse.from(repository.save(course));
    }

    public CourseResponse update(Long id, CourseRequest req, AuthUser user) {
        Course course = find(id);
        requireManage(course, user);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            throw new ConflictException("Archived courses cannot be edited. Restore the course first");
        }
        apply(course, req);
        // A non-trusted instructor editing a live course sends it back for review
        if (user.isInstructor() && !user.trusted() && course.getStatus() == CourseStatus.PUBLISHED) {
            course.setStatus(CourseStatus.PENDING_REVIEW);
        }
        return CourseResponse.from(repository.save(course));
    }

    public CourseResponse changeStatus(Long id, CourseStatus requested, AuthUser user) {
        Course course = find(id);
        requireManage(course, user);

        CourseStatus target = requested;
        if (user.isInstructor() && (requested == CourseStatus.PUBLISHED || requested == CourseStatus.PENDING_REVIEW)) {
            // Instructors never approve their own course, unless the admin marked them trusted
            target = user.trusted() ? CourseStatus.PUBLISHED : CourseStatus.PENDING_REVIEW;
            if (course.getStatus() == CourseStatus.PENDING_REVIEW) {
                throw new ConflictException("This course is already waiting for admin review");
            }
        }
        CourseStatus current = course.getStatus();
        if (!ALLOWED.getOrDefault(current, Set.of()).contains(target)) {
            throw new ConflictException("Cannot change status from " + current + " to " + requested);
        }
        course.setStatus(target);
        return CourseResponse.from(repository.save(course));
    }

    public void delete(Long id, AuthUser user) {
        Course course = find(id);
        requireManage(course, user);
        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new ConflictException(
                    "Only DRAFT courses can be deleted. Archive this course instead, so existing enrollments stay valid");
        }
        repository.delete(course);
    }

    /** Called by the course page. Only PUBLISHED courses are counted, and the owner's own views are ignored. */
    public void recordView(Long id, AuthUser user) {
        Course course = find(id);
        if (course.getStatus() != CourseStatus.PUBLISHED) {
            throw new ResourceNotFoundException("Course not found with id " + id);
        }
        Long viewerId = user == null ? null : user.userId();
        if (viewerId != null && viewerId.equals(course.getOwnerId())) {
            return;
        }
        if (viewerId != null && views.existsByCourseIdAndViewerIdAndViewedAtAfter(
                id, viewerId, Instant.now().minus(VIEW_DEDUPE_WINDOW))) {
            return;
        }
        views.save(new CourseView(id, viewerId));
    }

    // ------------------------------------------------------------------ helpers

    private Pageable pageable(int page, int size, String sort, String direction) {
        if (!SORTABLE.contains(sort)) {
            throw new BadRequestException("Cannot sort by '" + sort + "'. Allowed: " + String.join(", ", SORTABLE));
        }
        Sort.Direction dir;
        try {
            dir = Sort.Direction.valueOf(direction.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("direction must be 'asc' or 'desc'");
        }
        Sort order = Sort.by(dir, sort);
        if (!sort.equals("id")) {
            order = order.and(Sort.by(Sort.Direction.ASC, "id"));   // tie-breaker keeps paging stable
        }
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), order);
    }

    private PageResponse<CourseResponse> toPage(Page<Course> result) {
        return new PageResponse<>(
                result.getContent().stream().map(CourseResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private Course find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Course not found with id " + id));
    }

    private static boolean canManage(Course course, AuthUser user) {
        if (user == null) {
            return false;
        }
        return user.isAdmin() || (user.isInstructor() && user.userId().equals(course.getOwnerId()));
    }

    private static void requireManage(Course course, AuthUser user) {
        if (!canManage(course, user)) {
            throw new ForbiddenException("You can only manage your own courses");
        }
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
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
