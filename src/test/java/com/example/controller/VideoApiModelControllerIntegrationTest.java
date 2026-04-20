package com.example.controller;

import com.example.SpringbootDemoApplication;
import com.example.dto.VideoApiModelDTO;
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

import java.util.HashMap;
import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = SpringbootDemoApplication.class)
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class VideoApiModelControllerIntegrationTest {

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

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM video_api_models");
    }

    @Test
    @Order(1)
    @DisplayName("测试创建视频API模型 - 成功")
    void testCreateModel_Success() throws Exception {
        VideoApiModelDTO dto = new VideoApiModelDTO();
        dto.setModelName("Integration Test Model");
        dto.setModelCode("integration-test-model");
        dto.setDescription("Test description for integration test");
        dto.setApiUrl("https://integration.test.com/api");
        dto.setApiKey("test-api-key");
        dto.setStatus(1);

        Map<String, Object> config = new HashMap<>();
        config.put("maxTokens", 4096);
        config.put("temperature", 0.7);
        dto.setConfig(config);

        mockMvc.perform(post("/api/video-models")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.modelName", is("Integration Test Model")))
                .andExpect(jsonPath("$.modelCode", is("integration-test-model")))
                .andExpect(jsonPath("$.apiUrl", is("https://integration.test.com/api")))
                .andExpect(jsonPath("$.config.maxTokens", is(4096)));
    }

    @Test
    @Order(2)
    @DisplayName("测试创建视频API模型 - 模型代码已存在")
    void testCreateModel_DuplicateCode() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Existing Model", "existing-code", "Existing", "https://existing.com/api", 1
        );

        VideoApiModelDTO dto = new VideoApiModelDTO();
        dto.setModelName("New Model");
        dto.setModelCode("existing-code");
        dto.setApiUrl("https://new.com/api");
        dto.setStatus(1);

        mockMvc.perform(post("/api/video-models")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict());
    }

    @Test
    @Order(3)
    @DisplayName("测试获取所有视频API模型 - 成功")
    void testGetAllModels_Success() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Model 1", "model-1", "First model", "https://model1.com/api", 1
        );
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Model 2", "model-2", "Second model", "https://model2.com/api", 1
        );

        mockMvc.perform(get("/api/video-models"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].modelName", notNullValue()));
    }

    @Test
    @Order(4)
    @DisplayName("测试根据ID获取视频API模型 - 成功")
    void testGetModelById_Success() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Get by ID Model", "get-by-id-model", "Test model", "https://getbyid.com/api", 1
        );

        Long actualId = jdbcTemplate.queryForObject(
                "SELECT id FROM video_api_models WHERE model_code = ?",
                Long.class,
                "get-by-id-model"
        );

        mockMvc.perform(get("/api/video-models/{id}", actualId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelName", is("Get by ID Model")))
                .andExpect(jsonPath("$.modelCode", is("get-by-id-model")));
    }

    @Test
    @Order(5)
    @DisplayName("测试根据ID获取视频API模型 - 不存在")
    void testGetModelById_NotFound() throws Exception {
        mockMvc.perform(get("/api/video-models/{id}", 99999L))
                .andExpect(status().isNotFound());
    }

    @Test
    @Order(6)
    @DisplayName("测试根据模型代码获取视频API模型 - 成功")
    void testGetModelByCode_Success() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Code Lookup Model", "code-lookup-model", "Test model", "https://codelookup.com/api", 1
        );

        mockMvc.perform(get("/api/video-models/code/{modelCode}", "code-lookup-model"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelName", is("Code Lookup Model")))
                .andExpect(jsonPath("$.modelCode", is("code-lookup-model")));
    }

    @Test
    @Order(7)
    @DisplayName("测试更新视频API模型 - 成功")
    void testUpdateModel_Success() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Original Model", "original-model", "Original description", "https://original.com/api", 1
        );

        Long actualId = jdbcTemplate.queryForObject(
                "SELECT id FROM video_api_models WHERE model_code = ?",
                Long.class,
                "original-model"
        );

        VideoApiModelDTO updateDTO = new VideoApiModelDTO();
        updateDTO.setModelName("Updated Model");
        updateDTO.setModelCode("updated-model");
        updateDTO.setDescription("Updated description");
        updateDTO.setApiUrl("https://updated.com/api");
        updateDTO.setStatus(1);

        Map<String, Object> updatedConfig = new HashMap<>();
        updatedConfig.put("newParam", "newValue");
        updateDTO.setConfig(updatedConfig);

        mockMvc.perform(put("/api/video-models/{id}", actualId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modelName", is("Updated Model")))
                .andExpect(jsonPath("$.modelCode", is("updated-model")))
                .andExpect(jsonPath("$.description", is("Updated description")))
                .andExpect(jsonPath("$.apiUrl", is("https://updated.com/api")));
    }

    @Test
    @Order(8)
    @DisplayName("测试删除视频API模型 - 成功")
    void testDeleteModel_Success() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Delete Model", "delete-model", "To be deleted", "https://delete.com/api", 1
        );

        Long actualId = jdbcTemplate.queryForObject(
                "SELECT id FROM video_api_models WHERE model_code = ?",
                Long.class,
                "delete-model"
        );

        mockMvc.perform(delete("/api/video-models/{id}", actualId))
                .andExpect(status().isNoContent());

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM video_api_models WHERE id = ?",
                Integer.class,
                actualId
        );
        Assertions.assertEquals(0, count);
    }

    @Test
    @Order(9)
    @DisplayName("测试根据状态获取视频API模型列表 - 成功")
    void testGetModelsByStatus_Success() throws Exception {
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Active Model", "active-model", "Active", "https://active.com/api", 1
        );
        jdbcTemplate.update(
                "INSERT INTO video_api_models (model_name, model_code, description, api_url, status) VALUES (?, ?, ?, ?, ?)",
                "Inactive Model", "inactive-model", "Inactive", "https://inactive.com/api", 0
        );

        mockMvc.perform(get("/api/video-models/status/{status}", 1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));

        mockMvc.perform(get("/api/video-models/status/{status}", 0))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    @Order(10)
    @DisplayName("测试创建视频API模型 - 验证失败")
    void testCreateModel_ValidationError() throws Exception {
        VideoApiModelDTO dto = new VideoApiModelDTO();
        dto.setModelName("");
        dto.setModelCode("");
        dto.setStatus(1);

        mockMvc.perform(post("/api/video-models")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors", notNullValue()));
    }
}
