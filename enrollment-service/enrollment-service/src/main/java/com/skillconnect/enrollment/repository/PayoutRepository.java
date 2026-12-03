package com.skillconnect.enrollment.repository;

import com.skillconnect.enrollment.model.Payout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface PayoutRepository extends JpaRepository<Payout, Long> {

    List<Payout> findTop200ByOrderByIdDesc();

    List<Payout> findTop200ByInstructorIdOrderByIdDesc(Long instructorId);

    @Query("select sum(x.amount) from Payout x where x.instructorId = :instructorId")
    BigDecimal totalPaid(@Param("instructorId") Long instructorId);

    @Query("select sum(x.amount) from Payout x")
    BigDecimal totalPaidAll();

    // rows: [instructorId, sum(amount)]
    @Query("select x.instructorId, sum(x.amount) from Payout x group by x.instructorId")
    List<Object[]> totalPaidByInstructor();
}
