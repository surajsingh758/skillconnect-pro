package com.skillconnect.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class InstructorFlowTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    private ResultActions registerAs(String email, String role) throws Exception {
        String rolePart = role == null ? "" : ",\"role\":\"" + role + "\"";
        return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Test\",\"email\":\"" + email + "\",\"password\":\"secret123\"" + rolePart + "}"));
    }

    private JsonNode read(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private String adminToken() throws Exception {
        JsonNode login = read(mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"admin@skillconnect.com\",\"password\":\"Admin@123\"}")).andExpect(status().isOk()));
        return "Bearer " + login.get("token").asText();
    }

    @Test
    void register_withoutRole_createsStudent() throws Exception {
        registerAs("flow.student@test.com", null).andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void register_asInstructor_createsInstructor() throws Exception {
        registerAs("flow.instructor@test.com", "INSTRUCTOR").andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("INSTRUCTOR"));
    }

    @Test
    void register_asAdmin_returns400() throws Exception {
        registerAs("flow.fakeadmin@test.com", "ADMIN").andExpect(status().isBadRequest());
    }

    @Test
    void updateUpi_asInstructor_savesIt_andRejectsBadFormat() throws Exception {
        String token = "Bearer " + read(registerAs("flow.upi@test.com", "INSTRUCTOR")).get("token").asText();

        mockMvc.perform(patch("/api/auth/me/upi").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"upiId\":\"suraj@okaxis\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.upiId").value("suraj@okaxis"));

        mockMvc.perform(patch("/api/auth/me/upi").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"upiId\":\"abc\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateUpi_asStudent_returns403() throws Exception {
        String token = "Bearer " + read(registerAs("flow.upi.student@test.com", null)).get("token").asText();
        mockMvc.perform(patch("/api/auth/me/upi").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"upiId\":\"suraj@okaxis\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void setTrusted_asAdmin_worksOnInstructor_andFailsOnStudent() throws Exception {
        long instructorId = read(registerAs("flow.trust@test.com", "INSTRUCTOR")).get("userId").asLong();
        long studentId = read(registerAs("flow.trust.student@test.com", null)).get("userId").asLong();
        String admin = adminToken();

        mockMvc.perform(patch("/api/admin/users/" + instructorId + "/trusted").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"trusted\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trusted").value(true));

        mockMvc.perform(patch("/api/admin/users/" + studentId + "/trusted").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"trusted\":true}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void userStats_asAdmin_returnsCounts() throws Exception {
        mockMvc.perform(get("/api/admin/users/stats").header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.admins").isNumber())
                .andExpect(jsonPath("$.totalUsers").isNumber());
    }

    @Test
    void lookup_returnsNamesForIds() throws Exception {
        JsonNode reg = read(registerAs("flow.lookup@test.com", "INSTRUCTOR"));
        mockMvc.perform(get("/api/users/lookup").param("ids", reg.get("userId").asText())
                        .header("Authorization", "Bearer " + reg.get("token").asText()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Test"))
                .andExpect(jsonPath("$[0].role").value("INSTRUCTOR"));
    }
}
