package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    Optional<ChatMessage> findTopByCourseIdAndStudentIdOrderByIdDesc(Long courseId, Long studentId);

    List<ChatMessage> findByCourseIdAndStudentIdAndIdGreaterThanOrderByIdAsc(
            Long courseId, Long studentId, Long afterId, Pageable pageable);

    // Marks the other side's messages as read when someone opens the conversation
    @Modifying
    @Transactional
    @Query("update ChatMessage m set m.readAt = :now where m.courseId = :courseId and m.studentId = :studentId "
            + "and m.senderRole = :senderRole and m.readAt is null")
    int markRead(@Param("courseId") Long courseId, @Param("studentId") Long studentId,
                 @Param("senderRole") String senderRole, @Param("now") LocalDateTime now);

    // rows: [courseId, unread count] of instructor replies a student has not read
    @Query("select m.courseId, count(m) from ChatMessage m where m.studentId = :studentId "
            + "and m.senderRole = 'INSTRUCTOR' and m.readAt is null group by m.courseId")
    List<Object[]> unreadForStudent(@Param("studentId") Long studentId);

    // rows: [courseId, studentId, unread count] of student messages an instructor has not read
    @Query("select m.courseId, m.studentId, count(m) from ChatMessage m where m.instructorId = :instructorId "
            + "and m.senderRole = 'STUDENT' and m.readAt is null group by m.courseId, m.studentId")
    List<Object[]> unreadForInstructor(@Param("instructorId") Long instructorId);
}
