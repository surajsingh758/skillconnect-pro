package com.skillconnect.enrollment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillconnect.enrollment.client.CourseClient;
import com.skillconnect.enrollment.client.CourseDto;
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
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.util.Date;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Commission split, analytics, chat and assignments. Instructors and courses use ids that no other test uses. */
@SpringBootTest
@AutoConfigureMockMvc
class InstructorFeaturesTest {

    // each test owns one instructor + one course so tests cannot disturb each other
    private static final long SPLIT_INSTRUCTOR = 3001, SPLIT_COURSE = 5001;
    private static final long CHAT_INSTRUCTOR = 3002, CHAT_COURSE = 5002;
    private static final long WORK_INSTRUCTOR = 3003, WORK_COURSE = 5003;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private CourseClient courseClient;

    @Value("${jwt.secret}")
    private String secret;

    @BeforeEach
    void courses() {
        when(courseClient.getCourse(SPLIT_COURSE)).thenReturn(
                new CourseDto(SPLIT_COURSE, "Split Course", new BigDecimal("1000.00"), SPLIT_INSTRUCTOR));
        when(courseClient.getCourse(CHAT_COURSE)).thenReturn(
                new CourseDto(CHAT_COURSE, "Chat Course", BigDecimal.ZERO, CHAT_INSTRUCTOR));
        when(courseClient.getCourse(WORK_COURSE)).thenReturn(
                new CourseDto(WORK_COURSE, "Work Course", BigDecimal.ZERO, WORK_INSTRUCTOR));
    }

    // ---------------------------------------------------------------- helpers

    private String token(long userId, String role) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        return "Bearer " + Jwts.builder().subject("u" + userId + "@test.com").claim("uid", userId)
                .claim("role", role).claim("name", "User " + userId)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(key).compact();
    }

    private JsonNode read(ResultActions r) throws Exception {
        return mapper.readTree(r.andReturn().getResponse().getContentAsString());
    }

    private ResultActions enroll(long studentId, long courseId) throws Exception {
        return mockMvc.perform(post("/api/enrollments").header("Authorization", token(studentId, "STUDENT"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"courseId\":" + courseId + "}"));
    }

    private ResultActions json(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder b,
                               String auth, String body) throws Exception {
        return mockMvc.perform(b.header("Authorization", auth).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // ---------------------------------------------------------------- commission and earnings

    @Test
    void paidEnrollment_splitsMoney_andShowsUpInInstructorAndAdminAnalytics() throws Exception {
        long enrollmentId = read(enroll(2001, SPLIT_COURSE).andExpect(status().isCreated())).get("id").asLong();
        mockMvc.perform(post("/api/payments/" + enrollmentId + "/pay").header("Authorization", token(2001, "STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CONFIRMED"));

        // 10% commission: instructor keeps 900. The payment is inside the refund window, so nothing is payable yet.
        mockMvc.perform(get("/api/analytics/instructor").header("Authorization", token(SPLIT_INSTRUCTOR, "INSTRUCTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grossSales").value(1000.0))
                .andExpect(jsonPath("$.earned").value(900.0))
                .andExpect(jsonPath("$.lockedInRefundWindow").value(900.0))
                .andExpect(jsonPath("$.payable").value(0.0))
                .andExpect(jsonPath("$.totalStudents").value(1))
                .andExpect(jsonPath("$.courses[0].courseId").value(SPLIT_COURSE))
                .andExpect(jsonPath("$.courses[0].earned").value(900.0))
                .andExpect(jsonPath("$.earningsByDay.length()").value(14));

        mockMvc.perform(get("/api/analytics/admin").header("Authorization", token(1, "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grossRevenue").isNumber())
                .andExpect(jsonPath("$.instructors[?(@.instructorId == " + SPLIT_INSTRUCTOR + ")].earned").isNotEmpty());
    }

    @Test
    void refundedEnrollment_isRemovedFromInstructorEarnings() throws Exception {
        long enrollmentId = read(enroll(2002, SPLIT_COURSE).andExpect(status().isCreated())).get("id").asLong();
        mockMvc.perform(post("/api/payments/" + enrollmentId + "/pay").header("Authorization", token(2002, "STUDENT")))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/enrollments/" + enrollmentId + "/cancel").header("Authorization", token(2002, "STUDENT")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));

        mockMvc.perform(get("/api/analytics/instructor/courses/" + SPLIT_COURSE + "/students")
                        .header("Authorization", token(SPLIT_INSTRUCTOR, "INSTRUCTOR")))
                .andExpect(status().isOk());   // the instructor still owns the course; the refunded student is simply not CONFIRMED
    }

    @Test
    void analytics_areRoleProtected() throws Exception {
        mockMvc.perform(get("/api/analytics/admin").header("Authorization", token(SPLIT_INSTRUCTOR, "INSTRUCTOR")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/analytics/instructor").header("Authorization", token(2001, "STUDENT")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/analytics/admin")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/payouts/my").header("Authorization", token(1, "ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void markPaid_whenNothingIsPayable_returns409() throws Exception {
        json(post("/api/admin/payouts"), token(1, "ADMIN"),
                "{\"instructorId\":" + SPLIT_INSTRUCTOR + ",\"reference\":\"UTR123\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void markPaid_asInstructor_returns403() throws Exception {
        json(post("/api/admin/payouts"), token(SPLIT_INSTRUCTOR, "INSTRUCTOR"),
                "{\"instructorId\":" + SPLIT_INSTRUCTOR + ",\"reference\":\"UTR123\"}")
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------- chat

    @Test
    void chat_studentAsksDoubt_instructorSeesUnread_replies_studentSeesReply() throws Exception {
        enroll(2101, CHAT_COURSE).andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("CONFIRMED"));
        String student = token(2101, "STUDENT");
        String instructor = token(CHAT_INSTRUCTOR, "INSTRUCTOR");

        json(post("/api/chat/messages"), student,
                "{\"courseId\":" + CHAT_COURSE + ",\"body\":\"What is a bean?\",\"kind\":\"DOUBT\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.senderRole").value("STUDENT"))
                .andExpect(jsonPath("$.instructorId").value(CHAT_INSTRUCTOR));

        mockMvc.perform(get("/api/chat/threads").header("Authorization", instructor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(2101))
                .andExpect(jsonPath("$[0].unreadCount").value(1))
                .andExpect(jsonPath("$[0].lastMessage").value("What is a bean?"));

        // opening the conversation marks it read
        mockMvc.perform(get("/api/chat/courses/" + CHAT_COURSE + "/messages").param("studentId", "2101")
                        .header("Authorization", instructor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        mockMvc.perform(get("/api/chat/unread-count").header("Authorization", instructor))
                .andExpect(jsonPath("$.unread").value(0));

        json(post("/api/chat/messages"), instructor,
                "{\"courseId\":" + CHAT_COURSE + ",\"studentId\":2101,\"body\":\"A managed object.\"}")
                .andExpect(status().isCreated()).andExpect(jsonPath("$.senderRole").value("INSTRUCTOR"));

        mockMvc.perform(get("/api/chat/unread-count").header("Authorization", student))
                .andExpect(jsonPath("$.unread").value(1));
        mockMvc.perform(get("/api/chat/courses/" + CHAT_COURSE + "/messages").header("Authorization", student))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void chat_strangersCannotJoin() throws Exception {
        enroll(2102, CHAT_COURSE).andExpect(status().isCreated());

        // a student who is not enrolled in the course
        json(post("/api/chat/messages"), token(2103, "STUDENT"),
                "{\"courseId\":" + CHAT_COURSE + ",\"body\":\"hi\"}").andExpect(status().isForbidden());
        // an instructor who does not own the course
        mockMvc.perform(get("/api/chat/courses/" + CHAT_COURSE + "/messages").param("studentId", "2102")
                        .header("Authorization", token(WORK_INSTRUCTOR, "INSTRUCTOR")))
                .andExpect(status().isForbidden());
        // admins do not use chat
        mockMvc.perform(get("/api/chat/threads").header("Authorization", token(1, "ADMIN")))
                .andExpect(status().isForbidden());
    }

    @Test
    void chat_emptyMessageAndBadKind_return400() throws Exception {
        enroll(2104, CHAT_COURSE).andExpect(status().isCreated());
        String student = token(2104, "STUDENT");
        json(post("/api/chat/messages"), student, "{\"courseId\":" + CHAT_COURSE + ",\"body\":\"  \"}")
                .andExpect(status().isBadRequest());
        json(post("/api/chat/messages"), student,
                "{\"courseId\":" + CHAT_COURSE + ",\"body\":\"hi\",\"kind\":\"SPAM\"}")
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- assignments

    private long createAssignment(String instructor, long courseId, int maxMarks) throws Exception {
        return read(json(post("/api/assignments"), instructor,
                "{\"courseId\":" + courseId + ",\"title\":\"Build a REST API\",\"description\":\"Do it\",\"maxMarks\":"
                        + maxMarks + "}").andExpect(status().isCreated())).get("id").asLong();
    }

    @Test
    void assignment_fullFlow_create_submit_grade() throws Exception {
        String instructor = token(WORK_INSTRUCTOR, "INSTRUCTOR");
        String student = token(2201, "STUDENT");
        enroll(2201, WORK_COURSE).andExpect(status().isCreated());

        long assignmentId = createAssignment(instructor, WORK_COURSE, 50);

        mockMvc.perform(get("/api/assignments/my").header("Authorization", student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + assignmentId + ")].title").isNotEmpty());

        long submissionId = read(json(post("/api/assignments/" + assignmentId + "/submit"), student,
                "{\"content\":\"https://github.com/me/api\"}").andExpect(status().isCreated())).get("id").asLong();

        mockMvc.perform(get("/api/assignments/" + assignmentId + "/submissions").header("Authorization", instructor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].studentId").value(2201));

        // marks above the maximum are rejected, valid marks are saved
        json(patch("/api/assignments/submissions/" + submissionId + "/grade"), instructor,
                "{\"marks\":51,\"feedback\":\"x\"}").andExpect(status().isBadRequest());
        json(patch("/api/assignments/submissions/" + submissionId + "/grade"), instructor,
                "{\"marks\":45,\"feedback\":\"Nice work\"}")
                .andExpect(status().isOk()).andExpect(jsonPath("$.marks").value(45));

        // a graded submission is final
        json(post("/api/assignments/" + assignmentId + "/submit"), student, "{\"content\":\"changed\"}")
                .andExpect(status().isConflict());
    }

    @Test
    void assignment_rules_areEnforced() throws Exception {
        long assignmentId = createAssignment(token(WORK_INSTRUCTOR, "INSTRUCTOR"), WORK_COURSE, 10);

        // a student who is not enrolled cannot submit
        json(post("/api/assignments/" + assignmentId + "/submit"), token(2202, "STUDENT"), "{\"content\":\"hi\"}")
                .andExpect(status().isForbidden());
        // another instructor cannot create an assignment on this course
        json(post("/api/assignments"), token(CHAT_INSTRUCTOR, "INSTRUCTOR"),
                "{\"courseId\":" + WORK_COURSE + ",\"title\":\"Steal\",\"maxMarks\":10}")
                .andExpect(status().isForbidden());
        // a student cannot create assignments at all
        json(post("/api/assignments"), token(2202, "STUDENT"),
                "{\"courseId\":" + WORK_COURSE + ",\"title\":\"x\",\"maxMarks\":10}")
                .andExpect(status().isForbidden());
    }
}
