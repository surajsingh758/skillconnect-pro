package com.skillconnect.enrollment.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "enrollment_id", nullable = false)
    private Long enrollmentId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String provider;

    @Column(name = "provider_order_id", nullable = false)
    private String providerOrderId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    // Money split, fixed when the order is created. Refunded payments are excluded from every earnings total.
    @Column(name = "instructor_id")
    private Long instructorId;

    @Column(name = "commission_amount", precision = 10, scale = 2)
    private BigDecimal commissionAmount;

    @Column(name = "instructor_share", precision = 10, scale = 2)
    private BigDecimal instructorShare;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Payment() {
    }

    public Payment(Long enrollmentId, BigDecimal amount, String provider,
                   String providerOrderId, PaymentStatus status) {
        this.enrollmentId = enrollmentId;
        this.amount = amount;
        this.provider = provider;
        this.providerOrderId = providerOrderId;
        this.status = status;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getEnrollmentId() { return enrollmentId; }
    public BigDecimal getAmount() { return amount; }
    public String getProvider() { return provider; }
    public String getProviderOrderId() { return providerOrderId; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public Long getInstructorId() { return instructorId; }
    public BigDecimal getCommissionAmount() { return commissionAmount; }
    public BigDecimal getInstructorShare() { return instructorShare; }
    public void setSplit(Long instructorId, BigDecimal commissionAmount, BigDecimal instructorShare) {
        this.instructorId = instructorId;
        this.commissionAmount = commissionAmount;
        this.instructorShare = instructorShare;
    }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
