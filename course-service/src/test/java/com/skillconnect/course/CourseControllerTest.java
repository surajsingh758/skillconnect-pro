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

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CourseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    @Value("${jwt.secret}")
    private String secret;

    private String tokenFor(String role) {
        SecretKey key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        return "Bearer " + Jwts.builder().subject("user@test.com").claim("uid", 1).claim("role", role)
                .expiration(new Date(System.currentTimeMillis() + 60_000)).signWith(key).compact();
    }

    private String body(String title, String category, int fee) {
        return "{\"title\":\"" + title + "\",\"description\":\"Test course\",\"category\":\"" + category
                + "\",\"duration\":\"1 week\",\"trainer\":\"Test Trainer\",\"fee\":" + fee + "}";
    }

    /** Creates a course as ADMIN and returns its id. New courses are DRAFT. */
    private long createCourse(String title, String category, int fee) throws Exception {
        String json = mockMvc.perform(post("/api/courses")
                        .header("Authorization", tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body(title, category, fee)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("id").asLong();
    }

    private ResultActions setStatus(long id, String newStatus, String role) throws Exception {
        return mockMvc.perform(patch("/api/courses/" + id + "/status")
                .header("Authorization", tokenFor(role))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"" + newStatus + "\"}"));
    }

    // ---------------------------------------------------------------- security

    @Test
    void createCourse_asAdmin_returns201_asDraft() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .header("Authorization", tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Docker Basics", "DevOps", 500)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Docker Basics"))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void createCourse_asStudent_returns403() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .header("Authorization", tokenFor("STUDENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Hack", "X", 1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createCourse_withoutToken_returns401() throws Exception {
        mockMvc.perform(post("/api/courses")
                        .contentType(MediaType.APPLICATION_JSON).content(body("Hack", "X", 1)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getCourse_withUnknownId_returns404() throws Exception {
        mockMvc.perform(get("/api/courses/99999")).andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------- catalog: list, search, filter, sort, paging

    @Test
    void getCourses_isPublic_andReturnsSeededData() throws Exception {
        mockMvc.perform(get("/api/courses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isNotEmpty())
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    @Test
    void search_byKeyword_filtersResults() throws Exception {
        mockMvc.perform(get("/api/courses").param("keyword", "react"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("React for Beginners"));
    }

    @Test
    void filter_byCategory_returnsOnlyThatCategory() throws Exception {
        mockMvc.perform(get("/api/courses").param("category", "Backend"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));   // Java Fundamentals, Spring Boot Microservices
    }

    @Test
    void filter_byFeeRange_works() throws Exception {
        mockMvc.perform(get("/api/courses").param("maxFee", "0"))          // free courses
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/courses").param("minFee", "1000"))       // only the 1499 course
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Spring Boot Microservices"));
    }

    @Test
    void sort_byFeeAscending_putsFreeCoursesFirst() throws Exception {
        mockMvc.perform(get("/api/courses").param("sort", "fee").param("direction", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].fee").value(0));
    }

    @Test
    void paging_respectsSize_andCapsItAt50() throws Exception {
        mockMvc.perform(get("/api/courses").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.content.length()").value(2));

        mockMvc.perform(get("/api/courses").param("size", "1000"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50));
    }

    @Test
    void sort_byUnknownField_returns400() throws Exception {
        mockMvc.perform(get("/api/courses").param("sort", "password"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void filter_withMinFeeAboveMaxFee_returns400() throws Exception {
        mockMvc.perform(get("/api/courses").param("minFee", "500").param("maxFee", "100"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void categories_returnsDistinctPublishedCategories() throws Exception {
        mockMvc.perform(get("/api/courses/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(hasItem("Backend")))
                .andExpect(jsonPath("$").value(hasItem("Frontend")));
    }

    // ---------------------------------------------------------------- lifecycle: draft, published, archived

    @Test
    void draftCourse_isHiddenFromPublic_butVisibleToAdmin() throws Exception {
        long id = createCourse("Hidden Draft Course", "HiddenCat", 100);

        mockMvc.perform(get("/api/courses/" + id)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/courses").param("keyword", "Hidden Draft Course"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/courses/" + id).header("Authorization", tokenFor("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void publishArchiveRestore_changesPublicVisibility() throws Exception {
        long id = createCourse("Lifecycle Course", "LifecycleCat", 700);

        setStatus(id, "PUBLISHED", "ADMIN").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
        mockMvc.perform(get("/api/courses/" + id)).andExpect(status().isOk());

        setStatus(id, "ARCHIVED", "ADMIN").andExpect(status().isOk());
        mockMvc.perform(get("/api/courses/" + id)).andExpect(status().isNotFound());

        setStatus(id, "PUBLISHED", "ADMIN").andExpect(status().isOk());   // restore
        mockMvc.perform(get("/api/courses/" + id)).andExpect(status().isOk());
    }

    @Test
    void invalidStatusChange_returns409() throws Exception {
        long id = createCourse("Invalid Transition Course", "TransitionCat", 100);
        setStatus(id, "PUBLISHED", "ADMIN").andExpect(status().isOk());

        setStatus(id, "DRAFT", "ADMIN").andExpect(status().isConflict());   // PUBLISHED -> DRAFT is not allowed
    }

    @Test
    void changeStatus_asStudent_returns403() throws Exception {
        long id = createCourse("Student Cannot Publish", "StudentCat", 100);
        setStatus(id, "PUBLISHED", "STUDENT").andExpect(status().isForbidden());
    }

    @Test
    void deleteDraftCourse_returns204() throws Exception {
        long id = createCourse("Delete Me", "DeleteCat", 100);

        mockMvc.perform(delete("/api/courses/" + id).header("Authorization", tokenFor("ADMIN")))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/courses/" + id).header("Authorization", tokenFor("ADMIN")))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletePublishedCourse_returns409() throws Exception {
        long id = createCourse("Cannot Delete Published", "KeepCat", 100);
        setStatus(id, "PUBLISHED", "ADMIN").andExpect(status().isOk());

        mockMvc.perform(delete("/api/courses/" + id).header("Authorization", tokenFor("ADMIN")))
                .andExpect(status().isConflict());
    }

    @Test
    void editArchivedCourse_returns409() throws Exception {
        long id = createCourse("Archived Not Editable", "ArchivedCat", 100);
        setStatus(id, "ARCHIVED", "ADMIN").andExpect(status().isOk());

        mockMvc.perform(put("/api/courses/" + id)
                        .header("Authorization", tokenFor("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("New Title", "ArchivedCat", 100)))
                .andExpect(status().isConflict());
    }

    @Test
    void statusFilter_isIgnoredForPublic_andWorksForAdmin() throws Exception {
        createCourse("Draft For Filter", "FilterCat", 100);

        // anonymous users asking for DRAFT still only get PUBLISHED courses
        mockMvc.perform(get("/api/courses").param("status", "DRAFT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.status != 'PUBLISHED')]").isEmpty());

        // an admin can list drafts
        mockMvc.perform(get("/api/courses").param("status", "DRAFT").header("Authorization", tokenFor("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.status != 'DRAFT')]").isEmpty())
                .andExpect(jsonPath("$.totalElements").isNumber());
    }
}