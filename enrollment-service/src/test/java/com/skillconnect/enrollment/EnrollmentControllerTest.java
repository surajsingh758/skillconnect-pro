package com.skillconnect.enrollment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillconnect.enrollment.client.CourseClient;
import com.skillconnect.enrollment.client.CourseDto;
import com.skillconnect.enrollment.exception.ApiException;
import com.skillconnect.enrollment.model.Enrollment;
import com.skillconnect.enrollment.repository.EnrollmentRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class EnrollmentControllerTest {

    private static final long FREE_COURSE = 1001L;
    private static final long PAID_COURSE = 1002L;
    private static final long PAID_COURSE_2 = 1003L;
    private static final long MISSING_COURSE = 9999L;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @MockBean
    private CourseClient courseClient;   // course-service is faked, so the test needs no other service

    @Value("${jwt.secret}")
    private String secret;

    @BeforeEach
    void setUpCourses() {
        when(courseClient.getCourse(FREE_COURSE)).thenReturn(new CourseDto(FREE_COURSE, "Free Course", BigDecimal.ZERO));
        when(courseClient.getCourse(PAID_COURSE)).thenReturn(new CourseDto(PAID_COURSE, "Paid Course", new BigDecimal("999.00")));
        when(courseClient.getCourse(PAID_COURSE_2)).thenReturn(new CourseDto(PAID_COURSE_2, "Paid Course 2", new BigDecimal("500.00")));
        when(courseClient.getCourse(MISSING_COURSE)).thenThrow(new ApiException(HttpStatus.NOT_FOUND, "Course not found"));
    }

    // ---------------------------------------------------------------- helpers

    private String token(long userId, String role) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        return "Bearer " + Jwts.builder()
                .subject("student" + userId + "@test.com")
                .claim("uid", userId)
                .claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(key)
                .compact();
    }

    private ResultActions enroll(long studentId, long courseId) throws Exception {
        return mockMvc.perform(post("/api/enrollments")
                .header("Authorization", token(studentId, "STUDENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"courseId\":" + courseId + "}"));
    }

    private ResultActions pay(long studentId, long enrollmentId, boolean simulateFailure) throws Exception {
        return mockMvc.perform(post("/api/payments/" + enrollmentId + "/pay")
                .header("Authorization", token(studentId, "STUDENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"method\":\"UPI\",\"simulateFailure\":" + simulateFailure + "}"));
    }

    private ResultActions cancel(long studentId, long enrollmentId) throws Exception {
        return mockMvc.perform(post("/api/enrollments/" + enrollmentId + "/cancel")
                .header("Authorization", token(studentId, "STUDENT")));
    }

    private long idOf(ResultActions result) throws Exception {
        JsonNode json = mapper.readTree(result.andReturn().getResponse().getContentAsString());
        return json.get("id").asLong();
    }

    // ---------------------------------------------------------------- enroll and pay

    @Test
    void enrollInFreeCourse_isConfirmedImmediately() throws Exception {
        enroll(11, FREE_COURSE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.courseTitle").value("Free Course"));
    }

    @Test
    void enrollTwiceInSameCourse_returns409() throws Exception {
        enroll(12, FREE_COURSE).andExpect(status().isCreated());
        enroll(12, FREE_COURSE).andExpect(status().isConflict());
    }

    @Test
    void paidCourse_isPendingUntilPaid_thenConfirmed() throws Exception {
        long id = idOf(enroll(13, PAID_COURSE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT"))
                .andExpect(jsonPath("$.paymentStatus").value("CREATED")));

        pay(13, id, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));
    }

    @Test
    void failedPayment_canBeRetried() throws Exception {
        long id = idOf(enroll(14, PAID_COURSE_2).andExpect(status().isCreated()));

        pay(14, id, true)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FAILED"));

        // enrolling again after a failed payment is allowed and reuses the same enrollment
        long retryId = idOf(enroll(14, PAID_COURSE_2)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_PAYMENT")));

        pay(14, retryId, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void enrollInUnknownCourse_returns404() throws Exception {
        enroll(15, MISSING_COURSE).andExpect(status().isNotFound());
    }

    @Test
    void myEnrollments_returnsOnlyTheLoggedInStudentsRows() throws Exception {
        enroll(16, FREE_COURSE).andExpect(status().isCreated());
        enroll(17, FREE_COURSE).andExpect(status().isCreated());

        mockMvc.perform(get("/api/enrollments/my").header("Authorization", token(16, "STUDENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].studentId").value(16));
    }

    @Test
    void studentCannotPayForAnotherStudentsEnrollment() throws Exception {
        long id = idOf(enroll(18, PAID_COURSE).andExpect(status().isCreated()));
        pay(19, id, false).andExpect(status().isNotFound());
    }

    @Test
    void listAllEnrollments_isAdminOnly() throws Exception {
        mockMvc.perform(get("/api/enrollments").header("Authorization", token(20, "STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/enrollments").header("Authorization", token(1, "ADMIN")))
                .andExpect(status().isOk());
    }

    @Test
    void enrollWithoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/enrollments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"courseId\":" + FREE_COURSE + "}"))
                .andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- cancellation and refunds

    @Test
    void cancelFreeEnrollment_marksItCancelled() throws Exception {
        long id = idOf(enroll(21, FREE_COURSE).andExpect(status().isCreated()));

        cancel(21, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }

    @Test
    void cancelPaidEnrollmentInsideRefundWindow_refundsThePayment() throws Exception {
        long id = idOf(enroll(22, PAID_COURSE).andExpect(status().isCreated()));
        pay(22, id, false).andExpect(status().isOk());

        cancel(22, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));
    }

    @Test
    void cancelPaidEnrollmentAfterRefundWindow_cancelsWithoutRefund() throws Exception {
        long id = idOf(enroll(23, PAID_COURSE_2).andExpect(status().isCreated()));
        pay(23, id, false).andExpect(status().isOk());

        // pretend the student enrolled 30 days ago
        Enrollment enrollment = enrollmentRepository.findById(id).orElseThrow();
        enrollment.setEnrollmentDate(LocalDateTime.now().minusDays(30));
        enrollmentRepository.save(enrollment);

        cancel(23, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));   // money is kept
    }

    @Test
    void cancelUnpaidEnrollment_cancelsThePaymentOrder() throws Exception {
        long id = idOf(enroll(24, PAID_COURSE).andExpect(status().isCreated()));

        cancel(24, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("CANCELLED"));
    }

    @Test
    void cancelTwice_returns409() throws Exception {
        long id = idOf(enroll(25, FREE_COURSE).andExpect(status().isCreated()));

        cancel(25, id).andExpect(status().isOk());
        cancel(25, id).andExpect(status().isConflict());
    }

    @Test
    void studentCannotCancelAnotherStudentsEnrollment() throws Exception {
        long id = idOf(enroll(26, FREE_COURSE).andExpect(status().isCreated()));
        cancel(27, id).andExpect(status().isNotFound());
    }

    @Test
    void afterCancelling_theStudentCanEnrollAgain() throws Exception {
        long id = idOf(enroll(28, FREE_COURSE).andExpect(status().isCreated()));
        cancel(28, id).andExpect(status().isOk());

        enroll(28, FREE_COURSE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    // ---------------------------------------------------------------- admin views

    @Test
    void adminList_filtersByStudentAndCourse() throws Exception {
        enroll(29, FREE_COURSE).andExpect(status().isCreated());

        mockMvc.perform(get("/api/enrollments")
                        .param("studentId", "29").param("courseId", String.valueOf(FREE_COURSE))
                        .header("Authorization", token(1, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].courseTitle").value("Free Course"));
    }

    @Test
    void adminList_capsPageSizeAt50() throws Exception {
        mockMvc.perform(get("/api/enrollments").param("size", "1000")
                        .header("Authorization", token(1, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));
    }

    @Test
    void stats_showPerCourseCountsAndRevenue() throws Exception {
        enroll(30, FREE_COURSE).andExpect(status().isCreated());
        long paidId = idOf(enroll(31, PAID_COURSE).andExpect(status().isCreated()));
        pay(31, paidId, false).andExpect(status().isOk());

        mockMvc.perform(get("/api/enrollments/stats").header("Authorization", token(1, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.courseId == " + FREE_COURSE + ")].confirmed").isNotEmpty())
                .andExpect(jsonPath("$[?(@.courseId == " + PAID_COURSE + ")].revenue").isNotEmpty());
    }

    @Test
    void stats_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/api/enrollments/stats").header("Authorization", token(32, "STUDENT")))
                .andExpect(status().isForbidden());
    }
}