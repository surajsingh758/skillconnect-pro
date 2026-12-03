package com.skillconnect.enrollment.service;

import com.skillconnect.enrollment.client.CourseClient;
import com.skillconnect.enrollment.client.CourseDto;
import com.skillconnect.enrollment.dto.AssignmentRequest;
import com.skillconnect.enrollment.dto.AssignmentResponse;
import com.skillconnect.enrollment.dto.GradeRequest;
import com.skillconnect.enrollment.dto.SubmissionResponse;
import com.skillconnect.enrollment.exception.ApiException;
import com.skillconnect.enrollment.model.Assignment;
import com.skillconnect.enrollment.model.Enrollment;
import com.skillconnect.enrollment.model.EnrollmentStatus;
import com.skillconnect.enrollment.model.Submission;
import com.skillconnect.enrollment.repository.AssignmentRepository;
import com.skillconnect.enrollment.repository.EnrollmentRepository;
import com.skillconnect.enrollment.repository.SubmissionRepository;
import com.skillconnect.enrollment.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AssignmentService {

    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final EnrollmentRepository enrollments;
    private final CourseClient courseClient;

    public AssignmentService(AssignmentRepository assignments, SubmissionRepository submissions,
                             EnrollmentRepository enrollments, CourseClient courseClient) {
        this.assignments = assignments;
        this.submissions = submissions;
        this.enrollments = enrollments;
        this.courseClient = courseClient;
    }

    // ------------------------------------------------------------------ instructor

    @Transactional
    public AssignmentResponse create(AuthUser instructor, AssignmentRequest req) {
        CourseDto course = courseClient.getCourse(req.courseId());
        if (!instructor.userId().equals(course.ownerId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only add assignments to your own courses");
        }
        Assignment saved = assignments.save(new Assignment(req.courseId(), course.title(), instructor.userId(),
                req.title().trim(), req.description(), req.dueDate(), req.maxMarks()));
        return toResponse(saved, null, 0L);
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> submissionsOf(AuthUser user, Long assignmentId) {
        Assignment a = find(assignmentId);
        requireOwnerOrAdmin(user, a);
        return submissions.findByAssignmentIdOrderBySubmittedAtDesc(assignmentId).stream()
                .map(SubmissionResponse::from).toList();
    }

    @Transactional
    public SubmissionResponse grade(AuthUser instructor, Long submissionId, GradeRequest req) {
        Submission s = submissions.findById(submissionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Submission not found"));
        Assignment a = find(s.getAssignmentId());
        if (!instructor.userId().equals(a.getInstructorId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only grade submissions of your own assignments");
        }
        if (req.marks() > a.getMaxMarks()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Marks cannot be more than " + a.getMaxMarks());
        }
        s.grade(req.marks(), req.feedback());
        return SubmissionResponse.from(submissions.save(s));
    }

    // ------------------------------------------------------------------ student

    @Transactional
    public SubmissionResponse submit(AuthUser student, Long assignmentId, String content) {
        Assignment a = find(assignmentId);
        requireConfirmedEnrollment(student.userId(), a.getCourseId());
        if (a.getDueDate() != null && LocalDateTime.now().isAfter(a.getDueDate())) {
            throw new ApiException(HttpStatus.CONFLICT, "The deadline for this assignment has passed");
        }
        Submission existing = submissions.findByAssignmentIdAndStudentId(assignmentId, student.userId()).orElse(null);
        if (existing != null) {
            if (existing.getMarks() != null) {
                throw new ApiException(HttpStatus.CONFLICT, "This submission is already graded and cannot be changed");
            }
            existing.resubmit(content.trim());
            return SubmissionResponse.from(submissions.save(existing));
        }
        return SubmissionResponse.from(submissions.save(
                new Submission(assignmentId, student.userId(), student.name(), content.trim())));
    }

    /** All assignments of every course the student is enrolled in, each with the student's own submission. */
    @Transactional(readOnly = true)
    public List<AssignmentResponse> mine(AuthUser student) {
        List<Long> courseIds = enrollments.findByStudentIdAndStatus(student.userId(), EnrollmentStatus.CONFIRMED)
                .stream().map(Enrollment::getCourseId).toList();
        if (courseIds.isEmpty()) {
            return List.of();
        }
        return withMySubmissions(student, assignments.findByCourseIdInOrderByIdDesc(courseIds));
    }

    // ------------------------------------------------------------------ shared

    /** Students (enrolled), the course's instructor and admins can list a course's assignments. */
    @Transactional(readOnly = true)
    public List<AssignmentResponse> forCourse(AuthUser user, Long courseId) {
        List<Assignment> list = assignments.findByCourseIdOrderByIdDesc(courseId);
        if (user.isAdmin()) {
            return withCounts(list);
        }
        if (user.isInstructor()) {
            boolean owner = assignments.existsByCourseIdAndInstructorId(courseId, user.userId())
                    || enrollments.existsByCourseIdAndInstructorId(courseId, user.userId());
            if (!owner) {
                throw new ApiException(HttpStatus.FORBIDDEN, "This is not your course");
            }
            return withCounts(list);
        }
        requireConfirmedEnrollment(user.userId(), courseId);
        return withMySubmissions(user, list);
    }

    // ------------------------------------------------------------------ helpers

    private List<AssignmentResponse> withMySubmissions(AuthUser student, List<Assignment> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        List<Long> ids = list.stream().map(Assignment::getId).toList();
        Map<Long, Submission> mine = submissions.findByStudentIdAndAssignmentIdIn(student.userId(), ids).stream()
                .collect(Collectors.toMap(Submission::getAssignmentId, s -> s));
        return list.stream().map(a -> toResponse(a,
                mine.containsKey(a.getId()) ? SubmissionResponse.from(mine.get(a.getId())) : null, null)).toList();
    }

    private List<AssignmentResponse> withCounts(List<Assignment> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : submissions.countByAssignment(list.stream().map(Assignment::getId).toList())) {
            counts.put((Long) row[0], (Long) row[1]);
        }
        return list.stream().map(a -> toResponse(a, null, counts.getOrDefault(a.getId(), 0L))).toList();
    }

    private void requireConfirmedEnrollment(Long studentId, Long courseId) {
        boolean enrolled = enrollments.findByStudentIdAndCourseId(studentId, courseId)
                .map(e -> e.getStatus() == EnrollmentStatus.CONFIRMED).orElse(false);
        if (!enrolled) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You are not enrolled in this course");
        }
    }

    private static void requireOwnerOrAdmin(AuthUser user, Assignment a) {
        if (!user.isAdmin() && !user.userId().equals(a.getInstructorId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "This is not your assignment");
        }
    }

    private Assignment find(Long id) {
        return assignments.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Assignment not found"));
    }

    private static AssignmentResponse toResponse(Assignment a, SubmissionResponse mine, Long count) {
        return new AssignmentResponse(a.getId(), a.getCourseId(), a.getCourseTitle(), a.getInstructorId(),
                a.getTitle(), a.getDescription(), a.getDueDate(), a.getMaxMarks(), a.getCreatedAt(), mine, count);
    }
}
