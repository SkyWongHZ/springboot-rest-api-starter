package com.example.restapistarter;

import com.example.restapistarter.auth.dao.AccountDao;
import com.example.restapistarter.auth.model.domain.AccountDO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    private static final String AUTH_API = "/api/v1/auth";
    private static final String PASSWORD = "Starter@Test123";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private AccountDao accountDao;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private StringRedisTemplate redisTemplate;

    private String username;
    private String token;

    @BeforeEach
    void createAccount() {
        username = "auth-" + UUID.randomUUID().toString().substring(0, 12);
        LocalDateTime now = LocalDateTime.now();
        AccountDO account = new AccountDO();
        account.setUsername(username);
        account.setDisplayName("Auth Test User");
        account.setPasswordHash(passwordEncoder.encode(PASSWORD));
        account.setStatus(1);
        account.setGmtCreate(now);
        account.setGmtModify(now);
        account.setDeleted(0);
        accountDao.save(account);
    }

    @AfterEach
    void clearRedisState() {
        if (token != null) {
            redisTemplate.delete("rest-api-starter:auth:token:" + token);
        }
        redisTemplate.delete("rest-api-starter:auth:login-lock:" + username);
        redisTemplate.delete(
                "rest-api-starter:rate-limit:rest-api-starter:auth:login-failure:" + username);
    }

    @Test
    void loginMeReloginAndLogoutUseStatefulToken() throws Exception {
        String firstToken = login();

        mockMvc.perform(get(AUTH_API + "/me").header("Authorization", "Bearer " + firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.username").value(username));

        String secondToken = login();
        token = secondToken;

        mockMvc.perform(get(AUTH_API + "/me").header("token", firstToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(8));

        mockMvc.perform(post(AUTH_API + "/logout").header("token", secondToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data").value(true));

        mockMvc.perform(get(AUTH_API + "/me").header("token", secondToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(8));
    }

    @Test
    void missingAndExpiredLoginStateReturnBusinessErrors() throws Exception {
        mockMvc.perform(get(AUTH_API + "/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(8));

        token = login();
        redisTemplate.delete("rest-api-starter:auth:token:" + token);

        mockMvc.perform(get(AUTH_API + "/me").header("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(11));
    }

    @Test
    void repeatedPasswordFailuresTemporarilyLockLogin() throws Exception {
        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post(AUTH_API + "/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(loginJson("wrong-password")))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(23));
        }

        mockMvc.perform(post(AUTH_API + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(24));
    }

    private String login() throws Exception {
        MvcResult result = mockMvc.perform(post(AUTH_API + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.token").isNotEmpty())
                .andReturn();
        String issuedToken = readBody(result).path("data").path("token").asText();
        token = issuedToken;
        return issuedToken;
    }

    private String loginJson(String password) throws Exception {
        return objectMapper.writeValueAsString(new LoginPayload(username, password));
    }

    private JsonNode readBody(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private static class LoginPayload {
        private final String username;
        private final String password;

        private LoginPayload(String username, String password) {
            this.username = username;
            this.password = password;
        }

        public String getUsername() {
            return username;
        }

        public String getPassword() {
            return password;
        }
    }
}
