package com.skillconnect.course;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.crypto.SecretKey;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InstructorCourseTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Value("${jwt.secret}")
    private String secret;

    private String token(long uid, String role, boolean trusted) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        return "Bearer " + Jwts.builder().subject("u" + uid + "@test.com").claim("uid", uid).claim("role", role)
                .claim("name", "User " + uid).claim("trusted", trusted)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(key).compact();
    }

    private String body(String title) {
        return "{\"title\":\"" + title + "\",\"description\":\"d\",\"category\":\"Test\",\"duration\":\"1 week\","
                + "\"trainer\":\"\",\"fee\":100}";
    }

    private long create(String token, String title) throws Exception {
        String json = mockMvc.perform(post("/api/courses").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body(title)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }

    private ResultActions setStatus(long id, String newStatus, String token) throws Exception {
        return mockMvc.perform(patch("/api/courses/" + id + "/status").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + newStatus + "\"}"));
    }

    @Test
    void instructor_createsOwnDraftCourse_withTrainerNameFilledIn() throws Exception {
        String t = token(701, "INSTRUCTOR", false);
        mockMvc.perform(post("/api/courses").header("Authorization", t)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Own Draft")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.ownerId").value(701))
                .andExpect(jsonPath("$.trainer").value("User 701"));
    }

    @Test
    void nonTrustedInstructor_publish_goesToReview_thenAdminApproves() throws Exception {
        String instructor = token(702, "INSTRUCTOR", false);
        long id = create(instructor, "Needs Review");

        setStatus(id, "PUBLISHED", instructor).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
        mockMvc.perform(get("/api/courses/" + id)).andExpect(status().isNotFound());   // not public yet

        setStatus(id, "PUBLISHED", token(1, "ADMIN", false)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
        mockMvc.perform(get("/api/courses/" + id)).andExpect(status().isOk());
    }

    @Test
    void trustedInstructor_publish_goesLiveDirectly() throws Exception {
        String instructor = token(703, "INSTRUCTOR", true);
        long id = create(instructor, "Trusted Live");
        setStatus(id, "PUBLISHED", instructor).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
    }

    @Test
    void instructor_cannotTouchSomeoneElsesCourse() throws Exception {
        long id = create(token(704, "INSTRUCTOR", false), "Not Yours");
        String other = token(705, "INSTRUCTOR", false);

        mockMvc.perform(put("/api/courses/" + id).header("Authorization", other)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Hijack")))
                .andExpect(status().isForbidden());
        setStatus(id, "ARCHIVED", other).andExpect(status().isForbidden());
    }

    @Test
    void instructor_seesOwnDraft_inMine_andByIdButPublicDoesNot() throws Exception {
        String t = token(706, "INSTRUCTOR", false);
        long id = create(t, "Only Mine");

        mockMvc.perform(get("/api/courses/mine").header("Authorization", t))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/courses/" + id).header("Authorization", t)).andExpect(status().isOk());
        mockMvc.perform(get("/api/courses/" + id)).andExpect(status().isNotFound());
    }

    @Test
    void mine_asStudent_returns403() throws Exception {
        mockMvc.perform(get("/api/courses/mine").header("Authorization", token(9, "STUDENT", false)))
                .andExpect(status().isForbidden());
    }

    @Test
    void views_areCounted_forInstructorStats() throws Exception {
        String instructor = token(707, "INSTRUCTOR", true);
        long id = create(instructor, "Watched Course");
        setStatus(id, "PUBLISHED", instructor).andExpect(status().isOk());

        // a student and an anonymous visitor open the page; the same student twice counts once
        mockMvc.perform(post("/api/courses/" + id + "/view").header("Authorization", token(801, "STUDENT", false)))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/courses/" + id + "/view").header("Authorization", token(801, "STUDENT", false)))
                .andExpect(status().isNoContent());
        mockMvc.perform(post("/api/courses/" + id + "/view")).andExpect(status().isNoContent());

        mockMvc.perform(get("/api/courses/stats/instructor").header("Authorization", instructor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalViews").value(2))
                .andExpect(jsonPath("$.courses[0].uniqueViewers").value(1))
                .andExpect(jsonPath("$.viewsByDay.length()").value(14));
    }

    @Test
    void adminStats_asAdmin_works_asInstructor_403() throws Exception {
        mockMvc.perform(get("/api/courses/stats/admin").header("Authorization", token(1, "ADMIN", false)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCourses").isNumber());
        mockMvc.perform(get("/api/courses/stats/admin").header("Authorization", token(707, "INSTRUCTOR", true)))
                .andExpect(status().isForbidden());
    }
}
