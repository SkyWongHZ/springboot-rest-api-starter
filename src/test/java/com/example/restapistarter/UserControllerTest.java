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

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerTest {

    private static final String USERS_API = "/api/v1/users";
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

    private String token;
    private String accountUsername;

    @BeforeEach
    void login() throws Exception {
        accountUsername = "crud-auth-" + shortId();
        LocalDateTime now = LocalDateTime.now();
        AccountDO account = new AccountDO();
        account.setUsername(accountUsername);
        account.setDisplayName("CRUD Test Account");
        account.setPasswordHash(passwordEncoder.encode(PASSWORD));
        account.setStatus(1);
        account.setGmtCreate(now);
        account.setGmtModify(now);
        account.setDeleted(0);
        accountDao.save(account);

        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginPayload(accountUsername, PASSWORD))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andReturn();
        token = readBody(result).path("data").path("token").asText();
    }

    @AfterEach
    void clearRedisToken() {
        redisTemplate.delete("rest-api-starter:auth:token:" + token);
    }

    @Test
    void authenticatedCrudAndPaginationRunThroughTheFullLayering() throws Exception {
        String initialUsername = "user-" + shortId();
        MvcResult created = mockMvc.perform(post(USERS_API)
                        .header("token", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(initialUsername, "Starter User")))
                .andExpect(status().isOk())
                .andExpect(header().exists("X-Trace-Id"))
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.username").value(initialUsername))
                .andReturn();
        long userId = readBody(created).path("data").path("id").asLong();

        mockMvc.perform(get(USERS_API + "/" + userId).header("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.id").value(userId));

        mockMvc.perform(get(USERS_API)
                        .header("token", token)
                        .param("pageNum", "1")
                        .param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.total").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.data.list[0].id").value(userId));

        String updatedUsername = "updated-" + shortId();
        mockMvc.perform(put(USERS_API + "/" + userId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(userJson(updatedUsername, "Updated User")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data.username").value(updatedUsername));

        mockMvc.perform(delete(USERS_API + "/" + userId).header("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1))
                .andExpect(jsonPath("$.data").value(true));

        mockMvc.perform(get(USERS_API + "/" + userId).header("token", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(1001))
                .andExpect(jsonPath("$.msg").value("示例用户不存在"));
    }

    @Test
    void userApiRequiresLoginAndValidPagination() throws Exception {
        mockMvc.perform(get(USERS_API).param("pageNum", "1").param("pageSize", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(8));

        mockMvc.perform(get(USERS_API)
                        .header("token", token)
                        .param("pageNum", "1")
                        .param("pageSize", "101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(4))
                .andExpect(jsonPath("$.msg").value("页面尺寸不能大于 100"));
    }

    private String userJson(String username, String displayName) throws Exception {
        return objectMapper.writeValueAsString(new UserPayload(username, displayName));
    }

    private JsonNode readBody(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsByteArray());
    }

    private String shortId() {
        return UUID.randomUUID().toString().substring(0, 8);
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

    private static class UserPayload {
        private final String username;
        private final String displayName;

        private UserPayload(String username, String displayName) {
            this.username = username;
            this.displayName = displayName;
        }

        public String getUsername() {
            return username;
        }

        public String getDisplayName() {
            return displayName;
        }
    }
}
