package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.Payment;
import com.skillconnect.enrollment.model.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findTopByEnrollmentIdOrderByIdDesc(Long enrollmentId);

    // rows: [courseId, total]. Money actually kept: payments in the given status, grouped by course
    @Query("select e.courseId, sum(p.amount) from Payment p, Enrollment e "
            + "where p.enrollmentId = e.id and p.status = :status group by e.courseId")
    List<Object[]> revenueByCourse(@Param("status") PaymentStatus status);

    // ---- earnings. Every query takes a status, and callers only ever ask for SUCCESS (or REFUNDED for the refund total).

    // one row: [sum(amount), sum(commissionAmount), sum(instructorShare), count]. Sums are null when there are no rows.
    @Query("select sum(p.amount), sum(p.commissionAmount), sum(p.instructorShare), count(p) "
            + "from Payment p where p.status = :status")
    List<Object[]> totals(@Param("status") PaymentStatus status);

    @Query("select sum(p.amount) from Payment p where p.status = :status")
    BigDecimal sumAmount(@Param("status") PaymentStatus status);

    // rows: [instructorId, sales, sum(amount), sum(commissionAmount), sum(instructorShare)]
    @Query("select p.instructorId, count(p), sum(p.amount), sum(p.commissionAmount), sum(p.instructorShare) "
            + "from Payment p where p.status = :status and p.instructorId is not null group by p.instructorId")
    List<Object[]> totalsByInstructor(@Param("status") PaymentStatus status);

    // rows: [instructorId, sum(instructorShare)] for payments old enough to be outside the refund window
    @Query("select p.instructorId, sum(p.instructorShare) from Payment p "
            + "where p.status = :status and p.instructorId is not null and p.createdAt <= :cutoff group by p.instructorId")
    List<Object[]> settledShareByInstructor(@Param("status") PaymentStatus status, @Param("cutoff") LocalDateTime cutoff);

    // one row: [sales, sum(amount), sum(instructorShare)]
    @Query("select count(p), sum(p.amount), sum(p.instructorShare) from Payment p "
            + "where p.status = :status and p.instructorId = :instructorId")
    List<Object[]> totalsForInstructor(@Param("instructorId") Long instructorId, @Param("status") PaymentStatus status);

    @Query("select sum(p.instructorShare) from Payment p "
            + "where p.status = :status and p.instructorId = :instructorId and p.createdAt <= :cutoff")
    BigDecimal settledShareForInstructor(@Param("instructorId") Long instructorId, @Param("status") PaymentStatus status,
                                         @Param("cutoff") LocalDateTime cutoff);

    // rows: [courseId, sales, sum(amount), sum(instructorShare)]
    @Query("select e.courseId, count(p), sum(p.amount), sum(p.instructorShare) from Payment p, Enrollment e "
            + "where p.enrollmentId = e.id and p.status = :status and p.instructorId = :instructorId group by e.courseId")
    List<Object[]> earningsByCourse(@Param("instructorId") Long instructorId, @Param("status") PaymentStatus status);

    // rows: [createdAt, amount, commissionAmount, instructorShare]. The service groups them into days.
    @Query("select p.createdAt, p.amount, p.commissionAmount, p.instructorShare from Payment p "
            + "where p.status = :status and p.createdAt >= :since")
    List<Object[]> paymentsSince(@Param("status") PaymentStatus status, @Param("since") LocalDateTime since);

    @Query("select p.createdAt, p.amount, p.commissionAmount, p.instructorShare from Payment p "
            + "where p.status = :status and p.instructorId = :instructorId and p.createdAt >= :since")
    List<Object[]> paymentsSinceForInstructor(@Param("instructorId") Long instructorId,
                                              @Param("status") PaymentStatus status, @Param("since") LocalDateTime since);

    // Payments made before the split existed belong 100% to the platform
    @Modifying
    @Transactional
    @Query("update Payment p set p.commissionAmount = p.amount, p.instructorShare = :zero where p.commissionAmount is null")
    int backfillLegacySplit(@Param("zero") BigDecimal zero);
}
