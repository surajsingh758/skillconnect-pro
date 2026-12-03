package com.skillconnect.enrollment.service;

import com.skillconnect.enrollment.dto.ChatMessageRequest;
import com.skillconnect.enrollment.dto.ChatMessageResponse;
import com.skillconnect.enrollment.dto.ChatThreadResponse;
import com.skillconnect.enrollment.exception.ApiException;
import com.skillconnect.enrollment.model.ChatMessage;
import com.skillconnect.enrollment.model.Enrollment;
import com.skillconnect.enrollment.model.EnrollmentStatus;
import com.skillconnect.enrollment.repository.ChatMessageRepository;
import com.skillconnect.enrollment.repository.EnrollmentRepository;
import com.skillconnect.enrollment.security.AuthUser;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Doubt-solving chat between a student and the instructor of a course they are enrolled in.
 * Messages are stored and the UI polls (GET ...?afterId=lastId every few seconds).
 */
@Service
public class ChatService {

    private static final Set<String> KINDS = Set.of("DOUBT", "GENERAL");
    private static final int MAX_MESSAGES = 500;

    private final ChatMessageRepository messages;
    private final EnrollmentRepository enrollments;

    public ChatService(ChatMessageRepository messages, EnrollmentRepository enrollments) {
        this.messages = messages;
        this.enrollments = enrollments;
    }

    /** Conversations of the logged-in student or instructor, most recent activity first. */
    @Transactional(readOnly = true)
    public List<ChatThreadResponse> threads(AuthUser user) {
        List<Enrollment> mine;
        Map<String, Long> unread = new HashMap<>();
        if (user.isStudent()) {
            mine = enrollments.findByStudentIdAndStatus(user.userId(), EnrollmentStatus.CONFIRMED);
            for (Object[] r : messages.unreadForStudent(user.userId())) {
                unread.put(key((Long) r[0], user.userId()), (Long) r[1]);
            }
        } else if (user.isInstructor()) {
            mine = enrollments.findByInstructorIdAndStatus(user.userId(), EnrollmentStatus.CONFIRMED);
            for (Object[] r : messages.unreadForInstructor(user.userId())) {
                unread.put(key((Long) r[0], (Long) r[1]), (Long) r[2]);
            }
        } else {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only students and instructors can use chat");
        }

        List<ChatThreadResponse> threads = new ArrayList<>();
        for (Enrollment e : mine) {
            if (e.getInstructorId() == null) {
                continue;   // platform course: nobody to chat with
            }
            ChatMessage last = messages.findTopByCourseIdAndStudentIdOrderByIdDesc(e.getCourseId(), e.getStudentId())
                    .orElse(null);
            threads.add(new ChatThreadResponse(e.getCourseId(), e.getCourseTitle(), e.getStudentId(),
                    e.getStudentName(), e.getInstructorId(),
                    last == null ? null : last.getBody(), last == null ? null : last.getSenderRole(),
                    last == null ? null : last.getCreatedAt(),
                    unread.getOrDefault(key(e.getCourseId(), e.getStudentId()), 0L)));
        }
        threads.sort(Comparator.comparing(ChatThreadResponse::lastMessageAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return threads;
    }

    @Transactional(readOnly = true)
    public long unreadTotal(AuthUser user) {
        return threads(user).stream().mapToLong(ChatThreadResponse::unreadCount).sum();
    }

    /** Opens a conversation: returns messages (only newer than afterId when given) and marks the other side's as read. */
    @Transactional
    public List<ChatMessageResponse> open(AuthUser user, Long courseId, Long studentId, Long afterId) {
        Enrollment enrollment = membership(user, courseId, studentId);
        String otherSide = user.isStudent() ? "INSTRUCTOR" : "STUDENT";
        messages.markRead(courseId, enrollment.getStudentId(), otherSide, LocalDateTime.now());
        return messages.findByCourseIdAndStudentIdAndIdGreaterThanOrderByIdAsc(
                        courseId, enrollment.getStudentId(), afterId == null ? 0L : afterId, PageRequest.of(0, MAX_MESSAGES))
                .stream().map(ChatMessageResponse::from).toList();
    }

    @Transactional
    public ChatMessageResponse send(AuthUser user, ChatMessageRequest request) {
        Enrollment enrollment = membership(user, request.courseId(), request.studentId());
        if (enrollment.getStatus() != EnrollmentStatus.CONFIRMED) {
            throw new ApiException(HttpStatus.CONFLICT, "Chat is only open for confirmed enrollments");
        }
        String kind = request.kind() == null || request.kind().isBlank() ? "GENERAL" : request.kind().trim().toUpperCase();
        if (!KINDS.contains(kind)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "kind must be DOUBT or GENERAL");
        }
        String name = user.name() != null ? user.name() : user.isStudent() ? enrollment.getStudentName() : null;
        ChatMessage saved = messages.save(new ChatMessage(request.courseId(), enrollment.getStudentId(),
                enrollment.getInstructorId(), user.userId(), user.isStudent() ? "STUDENT" : "INSTRUCTOR",
                name, kind, request.body().trim()));
        return ChatMessageResponse.from(saved);
    }

    /**
     * A student may only talk about courses they are enrolled in, an instructor only with students of their own courses.
     * Returns the enrollment that links the two. Everyone else gets 403.
     */
    private Enrollment membership(AuthUser user, Long courseId, Long studentId) {
        if (user.isStudent()) {
            Enrollment e = enrollments.findByStudentIdAndCourseId(user.userId(), courseId)
                    .filter(x -> x.getStatus() == EnrollmentStatus.CONFIRMED || hasHistory(x))
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN,
                            "Enroll in this course to chat with its instructor"));
            requireInstructor(e);
            return e;
        }
        if (user.isInstructor()) {
            if (studentId == null) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "studentId is required");
            }
            Enrollment e = enrollments.findByStudentIdAndCourseId(studentId, courseId)
                    .filter(x -> user.userId().equals(x.getInstructorId()))
                    .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN,
                            "This student is not enrolled in one of your courses"));
            return e;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Only students and instructors can use chat");
    }

    // A student whose enrollment was cancelled can still read the old conversation
    private boolean hasHistory(Enrollment e) {
        return messages.findTopByCourseIdAndStudentIdOrderByIdDesc(e.getCourseId(), e.getStudentId()).isPresent();
    }

    private static void requireInstructor(Enrollment e) {
        if (e.getInstructorId() == null) {
            throw new ApiException(HttpStatus.CONFLICT, "This course has no instructor assigned to chat with");
        }
    }

    private static String key(Long courseId, Long studentId) {
        return courseId + ":" + studentId;
    }
}
