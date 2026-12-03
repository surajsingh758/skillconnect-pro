package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.Assignment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

    List<Assignment> findByCourseIdOrderByIdDesc(Long courseId);

    List<Assignment> findByCourseIdInOrderByIdDesc(Collection<Long> courseIds);

    boolean existsByCourseIdAndInstructorId(Long courseId, Long instructorId);
}
