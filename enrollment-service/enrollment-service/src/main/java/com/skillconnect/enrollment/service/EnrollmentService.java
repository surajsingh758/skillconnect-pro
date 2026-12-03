package com.skillconnect.enrollment.service;

import com.skillconnect.enrollment.client.CourseClient;
import com.skillconnect.enrollment.client.CourseDto;
import com.skillconnect.enrollment.dto.CourseEnrollmentStats;
import com.skillconnect.enrollment.dto.EnrollmentResponse;
import com.skillconnect.enrollment.dto.PageResponse;
import com.skillconnect.enrollment.dto.PayRequest;
import com.skillconnect.enrollment.exception.ApiException;
import com.skillconnect.enrollment.model.Enrollment;
import com.skillconnect.enrollment.model.EnrollmentStatus;
import com.skillconnect.enrollment.model.Payment;
import com.skillconnect.enrollment.model.PaymentStatus;
import com.skillconnect.enrollment.payment.PaymentProvider;
import com.skillconnect.enrollment.repository.EnrollmentRepository;
import com.skillconnect.enrollment.repository.EnrollmentSpecifications;
import com.skillconnect.enrollment.repository.PaymentRepository;
import com.skillconnect.enrollment.security.AuthUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class EnrollmentService {

    private final EnrollmentRepository enrollments;
    private final PaymentRepository payments;
    private final CourseClient courseClient;
    private final PaymentProvider paymentProvider;
    private final EmailService emailService;
    private final long refundWindowDays;
    private final BigDecimal commissionPercent;

    public EnrollmentService(EnrollmentRepository enrollments, PaymentRepository payments,
                             CourseClient courseClient, PaymentProvider paymentProvider,
                             EmailService emailService,
                             @Value("${app.refund-window-days}") long refundWindowDays,
                             @Value("${app.commission-percent:10}") BigDecimal commissionPercent) {
        this.enrollments = enrollments;
        this.payments = payments;
        this.courseClient = courseClient;
        this.paymentProvider = paymentProvider;
        this.emailService = emailService;
        this.refundWindowDays = refundWindowDays;
        this.commissionPercent = commissionPercent;
    }

    // ------------------------------------------------------------------ student actions

    /**
     * Free course  -> CONFIRMED immediately (+ email).
     * Paid course  -> PENDING_PAYMENT with a payment order; the student then calls pay().
     */
    @Transactional
    public EnrollmentResponse enroll(AuthUser user, Long courseId) {
        // 1. Microservice call: does the course exist and is it published? What does it cost?
        CourseDto course = courseClient.getCourse(courseId);
        BigDecimal fee = course.fee() == null ? BigDecimal.ZERO : course.fee();

        // 2. Duplicate check
        Optional<Enrollment> existing = enrollments.findByStudentIdAndCourseId(user.userId(), courseId);
        Enrollment enrollment;
        if (existing.isPresent()) {
            enrollment = existing.get();
            if (enrollment.getStatus() == EnrollmentStatus.CONFIRMED) {
                throw new ApiException(HttpStatus.CONFLICT, "You are already enrolled in this course");
            }
            if (enrollment.getStatus() == EnrollmentStatus.PENDING_PAYMENT) {
                throw new ApiException(HttpStatus.CONFLICT,
                        "Payment is pending for this course. Complete the payment to confirm your enrollment");
            }
            // FAILED or CANCELLED earlier: allow a fresh enrollment on the same row
            enrollment.setCourseTitle(course.title());
            enrollment.setAmount(fee);
            enrollment.setEnrollmentDate(LocalDateTime.now());
        } else {
            enrollment = new Enrollment(user.userId(), courseId, course.title(), fee,
                    LocalDateTime.now(), EnrollmentStatus.PENDING_PAYMENT);
        }
        enrollment.setInstructorId(course.ownerId());     // who earns from this enrollment (null = platform course)
        enrollment.setStudentName(user.name());

        // 3. Free vs paid
        if (fee.signum() <= 0) {
            enrollment.setStatus(EnrollmentStatus.CONFIRMED);
            enrollment = enrollments.save(enrollment);
            emailService.sendEnrollmentConfirmation(user.email(), enrollment.getCourseTitle(), enrollment.getAmount());
            return toResponse(enrollment, null);
        }

        enrollment.setStatus(EnrollmentStatus.PENDING_PAYMENT);
        enrollment = enrollments.save(enrollment);
        String orderId = paymentProvider.createOrder(enrollment.getId(), fee);
        Payment order = new Payment(enrollment.getId(), fee, paymentProvider.name(), orderId, PaymentStatus.CREATED);
        applySplit(order, course.ownerId(), fee);
        Payment payment = payments.save(order);
        return toResponse(enrollment, payment);
    }

    @Transactional
    public EnrollmentResponse pay(AuthUser user, Long enrollmentId, PayRequest request) {
        // A student can only pay for their own enrollment
        Enrollment enrollment = enrollments.findByIdAndStudentId(enrollmentId, user.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enrollment not found"));

        if (enrollment.getStatus() != EnrollmentStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "This enrollment is not awaiting payment (status: " + enrollment.getStatus() + ")");
        }
        Payment payment = payments.findTopByEnrollmentIdOrderByIdDesc(enrollmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "No payment order found for this enrollment"));

        boolean success = paymentProvider.charge(payment.getProviderOrderId(), request);
        payment.setStatus(success ? PaymentStatus.SUCCESS : PaymentStatus.FAILED);
        enrollment.setStatus(success ? EnrollmentStatus.CONFIRMED : EnrollmentStatus.FAILED);
        payments.save(payment);
        enrollments.save(enrollment);

        if (success) {
            emailService.sendEnrollmentConfirmation(user.email(), enrollment.getCourseTitle(), enrollment.getAmount());
        }
        return toResponse(enrollment, payment);
    }

    /**
     * Cancels an active enrollment (CONFIRMED or PENDING_PAYMENT).
     * A paid, confirmed enrollment is refunded in full when cancelled inside the refund window.
     * After the window it is still cancelled, but the payment stays SUCCESS (no refund).
     */
    @Transactional
    public EnrollmentResponse cancel(AuthUser user, Long enrollmentId) {
        Enrollment enrollment = enrollments.findByIdAndStudentId(enrollmentId, user.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Enrollment not found"));

        EnrollmentStatus current = enrollment.getStatus();
        if (current != EnrollmentStatus.CONFIRMED && current != EnrollmentStatus.PENDING_PAYMENT) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Only active enrollments can be cancelled (status: " + current + ")");
        }

        Payment payment = payments.findTopByEnrollmentIdOrderByIdDesc(enrollmentId).orElse(null);
        BigDecimal refunded = BigDecimal.ZERO;

        if (current == EnrollmentStatus.PENDING_PAYMENT) {
            if (payment != null && payment.getStatus() == PaymentStatus.CREATED) {
                payment.setStatus(PaymentStatus.CANCELLED);     // the unpaid order is no longer valid
                payments.save(payment);
            }
        } else if (payment != null && payment.getStatus() == PaymentStatus.SUCCESS && withinRefundWindow(enrollment)) {
            // Refund first. If it fails nothing has been changed yet, so the student can simply retry.
            if (!paymentProvider.refund(payment.getProviderOrderId(), payment.getAmount())) {
                throw new ApiException(HttpStatus.BAD_GATEWAY,
                        "The refund could not be processed. Your enrollment was not cancelled, please try again");
            }
            payment.setStatus(PaymentStatus.REFUNDED);
            payments.save(payment);
            refunded = payment.getAmount();
        }

        enrollment.setStatus(EnrollmentStatus.CANCELLED);
        enrollments.save(enrollment);
        emailService.sendCancellation(user.email(), enrollment.getCourseTitle(), refunded);
        return toResponse(enrollment, payment);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> myEnrollments(AuthUser user) {
        return enrollments.findByStudentIdOrderByEnrollmentDateDesc(user.userId()).stream()
                .map(e -> toResponse(e, payments.findTopByEnrollmentIdOrderByIdDesc(e.getId()).orElse(null)))
                .toList();
    }

    // ------------------------------------------------------------------ admin views

    @Transactional(readOnly = true)
    public PageResponse<EnrollmentResponse> adminSearch(Long courseId, EnrollmentStatus status, Long studentId,
                                                        int page, int size) {
        Sort order = Sort.by(Sort.Direction.DESC, "enrollmentDate").and(Sort.by(Sort.Direction.DESC, "id"));
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), order);

        Page<Enrollment> result = enrollments.findAll(
                EnrollmentSpecifications.filter(courseId, status, studentId), pageable);

        return new PageResponse<>(
                result.getContent().stream()
                        .map(e -> toResponse(e, payments.findTopByEnrollmentIdOrderByIdDesc(e.getId()).orElse(null)))
                        .toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    @Transactional(readOnly = true)
    public List<CourseEnrollmentStats> stats() {
        Map<Long, String> titles = new LinkedHashMap<>();
        Map<Long, Map<EnrollmentStatus, Long>> counts = new LinkedHashMap<>();
        for (Object[] row : enrollments.countByCourseAndStatus()) {
            Long courseId = (Long) row[0];
            titles.put(courseId, (String) row[1]);
            counts.computeIfAbsent(courseId, id -> new EnumMap<>(EnrollmentStatus.class))
                    .put((EnrollmentStatus) row[2], (Long) row[3]);
        }

        Map<Long, BigDecimal> revenue = new HashMap<>();
        for (Object[] row : payments.revenueByCourse(PaymentStatus.SUCCESS)) {
            revenue.put((Long) row[0], (BigDecimal) row[1]);
        }

        return counts.entrySet().stream().map(entry -> {
            Map<EnrollmentStatus, Long> c = entry.getValue();
            return new CourseEnrollmentStats(
                    entry.getKey(), titles.get(entry.getKey()),
                    c.getOrDefault(EnrollmentStatus.CONFIRMED, 0L),
                    c.getOrDefault(EnrollmentStatus.PENDING_PAYMENT, 0L),
                    c.getOrDefault(EnrollmentStatus.CANCELLED, 0L),
                    c.getOrDefault(EnrollmentStatus.FAILED, 0L),
                    revenue.getOrDefault(entry.getKey(), BigDecimal.ZERO));
        }).toList();
    }

    // ------------------------------------------------------------------ helpers

    /** Platform commission is a percentage of the fee. A course without an instructor is 100% platform money. */
    private void applySplit(Payment payment, Long instructorId, BigDecimal fee) {
        if (instructorId == null) {
            payment.setSplit(null, fee, BigDecimal.ZERO);
            return;
        }
        BigDecimal commission = fee.multiply(commissionPercent).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        payment.setSplit(instructorId, commission, fee.subtract(commission));
    }

    private boolean withinRefundWindow(Enrollment enrollment) {
        return enrollment.getEnrollmentDate().plusDays(refundWindowDays).isAfter(LocalDateTime.now());
    }

    private EnrollmentResponse toResponse(Enrollment e, Payment p) {
        return new EnrollmentResponse(e.getId(), e.getStudentId(), e.getCourseId(), e.getCourseTitle(),
                e.getAmount(), e.getStatus().name(), e.getEnrollmentDate(),
                p == null ? null : p.getStatus().name(),
                p == null ? null : p.getProviderOrderId());
    }
}