package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.skillconnect.enrollment.model.EnrollmentStatus;
import java.time.LocalDateTime;

import java.util.List;
import java.util.Optional;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long>, JpaSpecificationExecutor<Enrollment> {

    Optional<Enrollment> findByStudentIdAndCourseId(Long studentId, Long courseId);

    Optional<Enrollment> findByIdAndStudentId(Long id, Long studentId);

    List<Enrollment> findByStudentIdOrderByEnrollmentDateDesc(Long studentId);

    // rows: [courseId, courseTitle, status, count]
    @Query("select e.courseId, max(e.courseTitle), e.status, count(e) "
            + "from Enrollment e group by e.courseId, e.status order by e.courseId")
    List<Object[]> countByCourseAndStatus();

    List<Enrollment> findByStudentIdAndStatus(Long studentId, EnrollmentStatus status);

    List<Enrollment> findByInstructorIdAndStatus(Long instructorId, EnrollmentStatus status);

    List<Enrollment> findByCourseIdAndInstructorIdAndStatusOrderByEnrollmentDateDesc(
            Long courseId, Long instructorId, EnrollmentStatus status);

    boolean existsByCourseIdAndInstructorId(Long courseId, Long instructorId);

    long countByStatus(EnrollmentStatus status);

    long countByStatusAndEnrollmentDateAfter(EnrollmentStatus status, LocalDateTime since);

    long countByInstructorIdAndStatusAndEnrollmentDateAfter(Long instructorId, EnrollmentStatus status, LocalDateTime since);

    // rows: [courseId, courseTitle, status, count] for one instructor's courses
    @Query("select e.courseId, max(e.courseTitle), e.status, count(e) from Enrollment e "
            + "where e.instructorId = :instructorId group by e.courseId, e.status order by e.courseId")
    List<Object[]> countByCourseAndStatusForInstructor(@Param("instructorId") Long instructorId);
}
