package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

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
}