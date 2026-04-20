package com.example.controller;

import com.example.SpringbootDemoApplication;
import com.example.dto.UserDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.containers.RedisContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = SpringbootDemoApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class UserControllerIntegrationTest {

    @Container
    static MySQLContainer<?> mysqlContainer = new MySQLContainer<>(DockerImageName.parse("mysql:8.0.35"))
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test")
            .withInitScript("schema.sql");

    @Container
    static RedisContainer redisContainer = new RedisContainer<>(DockerImageName.parse("redis:7-alpine"));

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysqlContainer::getJdbcUrl);
        registry.add("spring.datasource.username", mysqlContainer::getUsername);
        registry.add("spring.datasource.password", mysqlContainer::getPassword);
        registry.add("spring.datasource.driver-class-name", mysqlContainer::getDriverClassName);
        registry.add("spring.data.redis.host", redisContainer::getHost);
        registry.add("spring.data.redis.port", redisContainer::getFirstMappedPort);
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static Long createdUserId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM users");
    }

    @Test
    @Order(1)
    @DisplayName("测试创建用户 - 成功")
    void testCreateUser_Success() throws Exception {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("integrationtest");
        userDTO.setPassword("testpassword123");
        userDTO.setEmail("integration@test.com");
        userDTO.setStatus(1);

        String response = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username", is("integrationtest")))
                .andExpect(jsonPath("$.email", is("integration@test.com")))
                .andReturn().getResponse().getContentAsString();

        createdUserId = objectMapper.readTree(response).get("id").asLong();
    }

    @Test
    @Order(2)
    @DisplayName("测试创建用户 - 用户名已存在")
    void testCreateUser_DuplicateUsername() throws Exception {
        jdbcTemplate.update("INSERT INTO users (username, password, email, status) VALUES (?, ?, ?, ?)",
                "existinguser", "password", "existing@test.com", 1);

        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("existinguser");
        userDTO.setPassword("password123");
        userDTO.setStatus(1);

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(3)
    @DisplayName("测试获取用户列表 - 成功")
    void testGetAllUsers_Success() throws Exception {
        jdbcTemplate.update("INSERT INTO users (username, password, email, status) VALUES (?, ?, ?, ?)",
                "user1", "pass1", "user1@test.com", 1);
        jdbcTemplate.update("INSERT INTO users (username, password, email, status) VALUES (?, ?, ?, ?)",
                "user2", "pass2", "user2@test.com", 1);

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].username", notNullValue()));
    }

    @Test
    @Order(4)
    @DisplayName("测试根据ID获取用户 - 成功")
    void testGetUserById_Success() throws Exception {
        Long id = jdbcTemplate.queryForObject(
                "INSERT INTO users (username, password, email, status) VALUES (?, ?, ?, ?)",
                statement -> {
                    statement.setString(1, "getuser");
                    statement.setString(2, "password");
                    statement.setString(3, "getuser@test.com");
                    statement.setInt(4, 1);
                },
                (rs, row) -> {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                    return null;
                }
        );

        Long actualId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE username = ?",
                Long.class,
                "getuser"
        );

        mockMvc.perform(get("/api/users/{id}", actualId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("getuser")))
                .andExpect(jsonPath("$.email", is("getuser@test.com")));
    }

    @Test
    @Order(5)
    @DisplayName("测试根据ID获取用户 - 不存在")
    void testGetUserById_NotFound() throws Exception {
        mockMvc.perform(get("/api/users/{id}", 99999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(6)
    @DisplayName("测试更新用户 - 成功")
    void testUpdateUser_Success() throws Exception {
        Long id = jdbcTemplate.queryForObject(
                "INSERT INTO users (username, password, email, status) VALUES (?, ?, ?, ?)",
                statement -> {
                    statement.setString(1, "updateuser");
                    statement.setString(2, "oldpassword");
                    statement.setString(3, "old@test.com");
                    statement.setInt(4, 1);
                },
                (rs, row) -> {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                    return null;
                }
        );

        Long actualId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE username = ?",
                Long.class,
                "updateuser"
        );

        UserDTO updateDTO = new UserDTO();
        updateDTO.setUsername("updateduser");
        updateDTO.setPassword("newpassword123");
        updateDTO.setEmail("updated@test.com");
        updateDTO.setStatus(1);

        mockMvc.perform(put("/api/users/{id}", actualId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username", is("updateduser")))
                .andExpect(jsonPath("$.email", is("updated@test.com")));
    }

    @Test
    @Order(7)
    @DisplayName("测试删除用户 - 成功")
    void testDeleteUser_Success() throws Exception {
        Long id = jdbcTemplate.queryForObject(
                "INSERT INTO users (username, password, email, status) VALUES (?, ?, ?, ?)",
                statement -> {
                    statement.setString(1, "deleteuser");
                    statement.setString(2, "password");
                    statement.setString(3, "delete@test.com");
                    statement.setInt(4, 1);
                },
                (rs, row) -> {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                    return null;
                }
        );

        Long actualId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE username = ?",
                Long.class,
                "deleteuser"
        );

        mockMvc.perform(delete("/api/users/{id}", actualId))
                .andExpect(status().isNoContent());

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ?",
                Integer.class,
                actualId
        );
        Assertions.assertEquals(0, count);
    }

    @Test
    @Order(8)
    @DisplayName("测试获取用户列表按状态筛选 - 成功")
    void testGetUsersByStatus_Success() throws Exception {
        jdbcTemplate.update("INSERT INTO users (username, password, email, status) VALUES (?, ?, ?, ?)",
                "activeuser", "pass", "active@test.com", 1);
        jdbcTemplate.update("INSERT INTO users (username, password, email, status) VALUES (?, ?, ?, ?)",
                "inactiveuser", "pass", "inactive@test.com", 0);

        mockMvc.perform(get("/api/users/status/{status}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/users/status/{status}", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @Order(9)
    @DisplayName("测试创建用户 - 验证失败")
    void testCreateUser_ValidationError() throws Exception {
        UserDTO userDTO = new UserDTO();
        userDTO.setUsername("ab");
        userDTO.setPassword("123");

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", notNullValue()));
    }
}
