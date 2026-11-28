package com.skillconnect.course.repository;

import com.skillconnect.course.model.Course;
import com.skillconnect.course.model.CourseStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public final class CourseSpecifications {

    private CourseSpecifications() {
    }

    public static Specification<Course> filter(String keyword, String category,
                                               BigDecimal minFee, BigDecimal maxFee,
                                               CourseStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), like),
                        cb.like(cb.lower(root.<String>get("description")), like),
                        cb.like(cb.lower(root.<String>get("trainer")), like)));
            }
            if (category != null && !category.isBlank()) {
                predicates.add(cb.equal(cb.lower(root.<String>get("category")), category.trim().toLowerCase()));
            }
            if (minFee != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.<BigDecimal>get("fee"), minFee));
            }
            if (maxFee != null) {
                predicates.add(cb.lessThanOrEqualTo(root.<BigDecimal>get("fee"), maxFee));
            }
            if (status != null) {
                predicates.add(cb.equal(root.<CourseStatus>get("status"), status));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}