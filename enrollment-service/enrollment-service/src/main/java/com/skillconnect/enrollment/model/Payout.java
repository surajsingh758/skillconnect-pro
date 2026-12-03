package com.skillconnect.enrollment.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A payment from the platform to an instructor (for example a UPI transfer), recorded by an admin. */
@Entity
@Table(name = "payouts")
public class Payout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "instructor_id", nullable = false)
    private Long instructorId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    // The UPI transaction id / UTR the admin received after paying
    @Column(nullable = false, length = 100)
    private String reference;

    @Column(length = 500)
    private String note;

    @Column(name = "paid_by", nullable = false)
    private Long paidBy;

    @Column(name = "paid_at", nullable = false)
    private LocalDateTime paidAt;

    protected Payout() {
    }

    public Payout(Long instructorId, BigDecimal amount, String reference, String note, Long paidBy) {
        this.instructorId = instructorId;
        this.amount = amount;
        this.reference = reference;
        this.note = note;
        this.paidBy = paidBy;
        this.paidAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getInstructorId() { return instructorId; }
    public BigDecimal getAmount() { return amount; }
    public String getReference() { return reference; }
    public String getNote() { return note; }
    public Long getPaidBy() { return paidBy; }
    public LocalDateTime getPaidAt() { return paidAt; }
}
