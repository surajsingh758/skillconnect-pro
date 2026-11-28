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
class AdminUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    private JsonNode read(ResultActions result) throws Exception {
        return mapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    private JsonNode register(String email) throws Exception {
        return read(mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated()));
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"));
    }

    private JsonNode adminLogin() throws Exception {
        return read(login("admin@skillconnect.com", "Admin@123").andExpect(status().isOk()));
    }

    private ResultActions setStatus(String adminToken, long userId, boolean enabled) throws Exception {
        return mockMvc.perform(patch("/api/admin/users/" + userId + "/status")
                .header("Authorization", "Bearer " + adminToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"enabled\":" + enabled + "}"));
    }

    @Test
    void listUsers_asStudent_returns403() throws Exception {
        String token = register("adm.student@test.com").get("token").asText();
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void listUsers_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void listUsers_asAdmin_searchesAndPages() throws Exception {
        register("adm.findme@test.com");
        String adminToken = adminLogin().get("token").asText();

        mockMvc.perform(get("/api/admin/users").param("keyword", "adm.findme")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value("adm.findme@test.com"));
    }

    @Test
    void changeRole_promotesStudentToAdmin() throws Exception {
        long studentId = register("adm.promote@test.com").get("userId").asLong();
        String adminToken = adminLogin().get("token").asText();

        mockMvc.perform(patch("/api/admin/users/" + studentId + "/role")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void admin_cannotChangeOrDisableTheirOwnAccount() throws Exception {
        JsonNode admin = adminLogin();
        String token = admin.get("token").asText();
        long adminId = admin.get("userId").asLong();

        mockMvc.perform(patch("/api/admin/users/" + adminId + "/role")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"role\":\"STUDENT\"}"))
                .andExpect(status().isBadRequest());

        setStatus(token, adminId, false).andExpect(status().isBadRequest());
    }

    @Test
    void disablingUser_blocksLoginAndRefresh_andEnablingRestoresIt() throws Exception {
        JsonNode student = register("adm.disable@test.com");
        long studentId = student.get("userId").asLong();
        String refreshToken = student.get("refreshToken").asText();
        String adminToken = adminLogin().get("token").asText();

        setStatus(adminToken, studentId, false)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));

        login("adm.disable@test.com", "secret123").andExpect(status().isForbidden());

        mockMvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
                .andExpect(status().isUnauthorized());          // their sessions were revoked

        setStatus(adminToken, studentId, true).andExpect(status().isOk());
        login("adm.disable@test.com", "secret123").andExpect(status().isOk());
    }
}
