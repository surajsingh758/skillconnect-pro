package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.Submission;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {

    Optional<Submission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);

    List<Submission> findByAssignmentIdOrderBySubmittedAtDesc(Long assignmentId);

    List<Submission> findByStudentIdAndAssignmentIdIn(Long studentId, Collection<Long> assignmentIds);

    // rows: [assignmentId, submissions]
    @Query("select s.assignmentId, count(s) from Submission s where s.assignmentId in :ids group by s.assignmentId")
    List<Object[]> countByAssignment(@Param("ids") Collection<Long> ids);

    // rows: [courseId, ungraded submissions] for one instructor's assignments
    @Query("select a.courseId, count(s) from Submission s, Assignment a "
            + "where s.assignmentId = a.id and a.instructorId = :instructorId and s.marks is null group by a.courseId")
    List<Object[]> ungradedByCourse(@Param("instructorId") Long instructorId);
}
