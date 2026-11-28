package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.Payment;
import com.skillconnect.enrollment.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findTopByEnrollmentIdOrderByIdDesc(Long enrollmentId);

    // rows: [courseId, total]. Money actually kept: payments in the given status, grouped by course
    @Query("select e.courseId, sum(p.amount) from Payment p, Enrollment e "
            + "where p.enrollmentId = e.id and p.status = :status group by e.courseId")
    List<Object[]> revenueByCourse(@Param("status") PaymentStatus status);
}