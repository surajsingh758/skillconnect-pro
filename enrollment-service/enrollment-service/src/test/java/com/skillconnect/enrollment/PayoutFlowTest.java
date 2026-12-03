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

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.util.Date;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A refund window of 0 days makes every payment payable straight away, so the "Mark as paid" flow can be tested.
 * It uses its own in-memory database, so it cannot disturb the other tests.
 */
@SpringBootTest(properties = {
        "app.refund-window-days=0",
        "spring.datasource.url=jdbc:h2:mem:payouttest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
class PayoutFlowTest {

    private static final long INSTRUCTOR = 3101, COURSE = 5101;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private CourseClient courseClient;

    @Value("${jwt.secret}")
    private String secret;

    @BeforeEach
    void course() {
        when(courseClient.getCourse(COURSE)).thenReturn(
                new CourseDto(COURSE, "Payout Course", new BigDecimal("500.00"), INSTRUCTOR));
    }

    private String token(long userId, String role) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        return "Bearer " + Jwts.builder().subject("u" + userId + "@test.com").claim("uid", userId)
                .claim("role", role).claim("name", "User " + userId)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(key).compact();
    }

    @Test
    void adminMarksInstructorAsPaid_balanceDrops_andOverpayingIsRejected() throws Exception {
        String studentToken = token(2301, "STUDENT");
        String body = mockMvc.perform(post("/api/enrollments").header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"courseId\":" + COURSE + "}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode enrollment = mapper.readTree(body);
        mockMvc.perform(post("/api/payments/" + enrollment.get("id").asLong() + "/pay").header("Authorization", studentToken))
                .andExpect(status().isOk());

        String admin = token(1, "ADMIN");
        String instructor = token(INSTRUCTOR, "INSTRUCTOR");

        // 500 fee, 10% commission -> 450 payable
        mockMvc.perform(get("/api/payouts/my").header("Authorization", instructor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.payable").value(450.0));

        // paying more than the balance is rejected
        mockMvc.perform(post("/api/admin/payouts").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instructorId\":" + INSTRUCTOR + ",\"amount\":500.00,\"reference\":\"UTR1\"}"))
                .andExpect(status().isConflict());

        // pay the full balance (amount left out)
        mockMvc.perform(post("/api/admin/payouts").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instructorId\":" + INSTRUCTOR + ",\"reference\":\"UTR2\",\"note\":\"Dec payout\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(450.0))
                .andExpect(jsonPath("$.reference").value("UTR2"));

        mockMvc.perform(get("/api/payouts/my").header("Authorization", instructor))
                .andExpect(jsonPath("$.payable").value(0.0))
                .andExpect(jsonPath("$.paidOut").value(450.0))
                .andExpect(jsonPath("$.payouts.length()").value(1));

        // nothing left to pay
        mockMvc.perform(post("/api/admin/payouts").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instructorId\":" + INSTRUCTOR + ",\"reference\":\"UTR3\"}"))
                .andExpect(status().isConflict());

        // the reference is mandatory
        mockMvc.perform(post("/api/admin/payouts").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"instructorId\":" + INSTRUCTOR + "}"))
                .andExpect(status().isBadRequest());
    }
}
