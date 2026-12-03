package com.skillconnect.course.repository;

import com.skillconnect.course.model.Course;
import com.skillconnect.course.model.CourseStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    List<Course> findByOwnerIdOrderByIdDesc(Long ownerId);

    long countByStatus(CourseStatus status);

    @Query("select distinct c.category from Course c where c.status = :status order by c.category")
    List<String> findDistinctCategories(@Param("status") CourseStatus status);
}