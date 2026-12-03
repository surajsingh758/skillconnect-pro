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

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper mapper;

    private void register(String email) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated());
    }

    private JsonNode registerAndRead(String email) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"" + email + "\",\"password\":\"secret123\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body);
    }

    private ResultActions refresh(String refreshToken) throws Exception {
        return mockMvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"));
    }

    // ---------------------------------------------------------------- register / login

    @Test
    void registerThenLogin_returnsTokenAndStudentRole() throws Exception {
        register("login.ok@test.com");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"login.ok@test.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("STUDENT"));
    }

    @Test
    void login_withWrongPassword_returns401() throws Exception {
        register("login.bad@test.com");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"login.bad@test.com\",\"password\":\"wrong-pass\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void register_withDuplicateEmail_returns409() throws Exception {
        register("dup@test.com");

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"dup@test.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void register_withInvalidEmail_returns400() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Test\",\"email\":\"not-an-email\",\"password\":\"secret123\"}"))
                .andExpect(status().isBadRequest());
    }

    // ---------------------------------------------------------------- refresh tokens

    @Test
    void refresh_returnsNewTokenPair_andRotates() throws Exception {
        String first = registerAndRead("rotate@test.com").get("refreshToken").asText();

        String body = refresh(first).andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        assertNotEquals(first, mapper.readTree(body).get("refreshToken").asText());
    }

    @Test
    void reusingAnOldRefreshToken_revokesTheWholeSession() throws Exception {
        String first = registerAndRead("reuse@test.com").get("refreshToken").asText();
        String body = refresh(first).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String second = mapper.readTree(body).get("refreshToken").asText();

        refresh(first).andExpect(status().isUnauthorized());    // reuse detected
        refresh(second).andExpect(status().isUnauthorized());   // the new token was revoked too
    }

    @Test
    void logout_revokesTheRefreshToken() throws Exception {
        String token = registerAndRead("logout@test.com").get("refreshToken").asText();

        mockMvc.perform(post("/api/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + token + "\"}"))
                .andExpect(status().isNoContent());

        refresh(token).andExpect(status().isUnauthorized());
    }

    @Test
    void refresh_withGarbageToken_returns401() throws Exception {
        refresh("not-a-real-token").andExpect(status().isUnauthorized());
    }

    // ---------------------------------------------------------------- me / change password

    @Test
    void me_withToken_returnsProfile() throws Exception {
        String token = registerAndRead("me@test.com").get("token").asText();

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("me@test.com"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.enabled").value(true));
    }

    @Test
    void me_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void changePassword_replacesPassword_andEndsOtherSessions() throws Exception {
        JsonNode registered = registerAndRead("change@test.com");
        String token = registered.get("token").asText();
        String refreshToken = registered.get("refreshToken").asText();

        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"secret123\",\"newPassword\":\"newSecret456\"}"))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"change@test.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isUnauthorized());                       // old password is dead

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"change@test.com\",\"password\":\"newSecret456\"}"))
                .andExpect(status().isOk());                                 // new password works

        refresh(refreshToken).andExpect(status().isUnauthorized());          // old session is revoked
    }

    @Test
    void changePassword_withWrongCurrentPassword_returns400() throws Exception {
        String token = registerAndRead("wrongcur@test.com").get("token").asText();

        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"currentPassword\":\"not-it\",\"newPassword\":\"newSecret456\"}"))
                .andExpect(status().isBadRequest());
    }
}
