package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.Enrollment;
import com.skillconnect.enrollment.model.EnrollmentStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class EnrollmentSpecifications {

    private EnrollmentSpecifications() {
    }

    /** Only the filters that were actually sent are applied. */
    public static Specification<Enrollment> filter(Long courseId, EnrollmentStatus status, Long studentId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (courseId != null) {
                predicates.add(cb.equal(root.<Long>get("courseId"), courseId));
            }
            if (studentId != null) {
                predicates.add(cb.equal(root.<Long>get("studentId"), studentId));
            }
            if (status != null) {
                predicates.add(cb.equal(root.<EnrollmentStatus>get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}