package com.example.service;

import com.example.dto.VideoApiModelDTO;
import com.example.dto.VideoApiModelResponseDTO;
import com.example.entity.VideoApiModel;
import com.example.exception.DuplicateResourceException;
import com.example.exception.ResourceNotFoundException;
import com.example.mapper.VideoApiModelMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VideoApiModelServiceTest {

    @Mock
    private VideoApiModelMapper modelMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private VideoApiModelService modelService;

    private VideoApiModel testModel;
    private VideoApiModelDTO testModelDTO;

    @BeforeEach
    void setUp() {
        Map<String, Object> config = new HashMap<>();
        config.put("maxTokens", 4096);
        config.put("temperature", 0.7);

        testModel = new VideoApiModel();
        testModel.setId(1L);
        testModel.setModelName("GPT-4 Vision");
        testModel.setModelCode("gpt-4-vision");
        testModel.setDescription("OpenAI GPT-4 Vision API");
        testModel.setApiUrl("https://api.openai.com/v1/chat/completions");
        testModel.setApiKey("test-key");
        testModel.setStatus(1);
        testModel.setConfig(config);
        testModel.setCreatedAt(LocalDateTime.now());
        testModel.setUpdatedAt(LocalDateTime.now());

        testModelDTO = new VideoApiModelDTO();
        testModelDTO.setModelName("New Model");
        testModelDTO.setModelCode("new-model");
        testModelDTO.setDescription("Test description");
        testModelDTO.setApiUrl("https://test.example.com/api");
        testModelDTO.setApiKey("new-key");
        testModelDTO.setStatus(1);
        testModelDTO.setConfig(new HashMap<>());
    }

    @Test
    @DisplayName("测试findAll - 成功返回模型列表")
    void testFindAll_Success() {
        VideoApiModel model2 = new VideoApiModel();
        model2.setId(2L);
        model2.setModelName("Model 2");
        model2.setModelCode("model-2");
        model2.setStatus(1);

        when(modelMapper.findAll()).thenReturn(Arrays.asList(testModel, model2));

        List<VideoApiModelResponseDTO> result = modelService.findAll();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("GPT-4 Vision", result.get(0).getModelName());
        assertEquals("Model 2", result.get(1).getModelName());
        verify(modelMapper, times(1)).findAll();
    }

    @Test
    @DisplayName("测试findById - 缓存命中")
    void testFindById_CacheHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(eq("video_model:1"))).thenReturn(testModel);

        VideoApiModelResponseDTO result = modelService.findById(1L);

        assertNotNull(result);
        assertEquals("GPT-4 Vision", result.getModelName());
        verify(modelMapper, never()).findById(any());
    }

    @Test
    @DisplayName("测试findById - 缓存未命中，从数据库获取")
    void testFindById_CacheMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(eq("video_model:1"))).thenReturn(null);
        when(modelMapper.findById(1L)).thenReturn(Optional.of(testModel));

        VideoApiModelResponseDTO result = modelService.findById(1L);

        assertNotNull(result);
        assertEquals("GPT-4 Vision", result.getModelName());
        verify(modelMapper, times(1)).findById(1L);
    }

    @Test
    @DisplayName("测试findById - 模型不存在")
    void testFindById_NotFound() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(eq("video_model:99"))).thenReturn(null);
        when(modelMapper.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> modelService.findById(99L));
    }

    @Test
    @DisplayName("测试findByModelCode - 缓存命中")
    void testFindByModelCode_CacheHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(eq("video_model:code:gpt-4-vision"))).thenReturn(testModel);

        VideoApiModelResponseDTO result = modelService.findByModelCode("gpt-4-vision");

        assertNotNull(result);
        assertEquals("GPT-4 Vision", result.getModelName());
        verify(modelMapper, never()).findByModelCode(any());
    }

    @Test
    @DisplayName("测试findByModelCode - 缓存未命中")
    void testFindByModelCode_CacheMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(eq("video_model:code:gpt-4-vision"))).thenReturn(null);
        when(modelMapper.findByModelCode("gpt-4-vision")).thenReturn(Optional.of(testModel));

        VideoApiModelResponseDTO result = modelService.findByModelCode("gpt-4-vision");

        assertNotNull(result);
        assertEquals("GPT-4 Vision", result.getModelName());
        verify(modelMapper, times(1)).findByModelCode("gpt-4-vision");
    }

    @Test
    @DisplayName("测试findByModelCode - 模型不存在")
    void testFindByModelCode_NotFound() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenReturn(null);
        when(modelMapper.findByModelCode("nonexistent")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> modelService.findByModelCode("nonexistent"));
    }

    @Test
    @DisplayName("测试create - 成功创建模型")
    void testCreate_Success() {
        when(modelMapper.existsByModelCode("new-model")).thenReturn(false);
        doAnswer(invocation -> {
            VideoApiModel model = invocation.getArgument(0);
            model.setId(3L);
            return null;
        }).when(modelMapper).insert(any(VideoApiModel.class));

        VideoApiModelResponseDTO result = modelService.create(testModelDTO);

        assertNotNull(result);
        assertEquals(3L, result.getId());
        assertEquals("New Model", result.getModelName());
        verify(modelMapper, times(1)).existsByModelCode("new-model");
        verify(modelMapper, times(1)).insert(any(VideoApiModel.class));
    }

    @Test
    @DisplayName("测试create - 模型代码已存在")
    void testCreate_DuplicateCode() {
        when(modelMapper.existsByModelCode("new-model")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> modelService.create(testModelDTO));
        verify(modelMapper, times(1)).existsByModelCode("new-model");
        verify(modelMapper, never()).insert(any());
    }

    @Test
    @DisplayName("测试update - 成功更新模型")
    void testUpdate_Success() {
        VideoApiModelDTO updateDTO = new VideoApiModelDTO();
        updateDTO.setModelName("Updated Model");
        updateDTO.setModelCode("updated-code");
        updateDTO.setDescription("Updated description");
        updateDTO.setApiUrl("https://updated.example.com/api");
        updateDTO.setStatus(1);

        when(modelMapper.findById(1L)).thenReturn(Optional.of(testModel));
        when(modelMapper.existsByModelCode("updated-code")).thenReturn(false);

        VideoApiModelResponseDTO result = modelService.update(1L, updateDTO);

        assertNotNull(result);
        assertEquals("Updated Model", result.getModelName());
        assertEquals("updated-code", result.getModelCode());
        verify(modelMapper, times(1)).update(any(VideoApiModel.class));
        verify(redisTemplate, times(2)).delete(anyString());
    }

    @Test
    @DisplayName("测试update - 模型代码已被其他模型使用")
    void testUpdate_DuplicateCode() {
        VideoApiModelDTO updateDTO = new VideoApiModelDTO();
        updateDTO.setModelName("Updated");
        updateDTO.setModelCode("existing-code");
        updateDTO.setStatus(1);

        when(modelMapper.findById(1L)).thenReturn(Optional.of(testModel));
        when(modelMapper.existsByModelCode("existing-code")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> modelService.update(1L, updateDTO));
    }

    @Test
    @DisplayName("测试update - 模型不存在")
    void testUpdate_NotFound() {
        VideoApiModelDTO updateDTO = new VideoApiModelDTO();
        updateDTO.setModelName("Updated");
        updateDTO.setModelCode("code");
        updateDTO.setStatus(1);

        when(modelMapper.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> modelService.update(99L, updateDTO));
    }

    @Test
    @DisplayName("测试delete - 成功删除模型")
    void testDelete_Success() {
        when(modelMapper.findById(1L)).thenReturn(Optional.of(testModel));

        modelService.delete(1L);

        verify(modelMapper, times(1)).deleteById(1L);
        verify(redisTemplate, times(2)).delete(anyString());
    }

    @Test
    @DisplayName("测试delete - 模型不存在")
    void testDelete_NotFound() {
        when(modelMapper.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> modelService.delete(99L));
        verify(modelMapper, never()).deleteById(any());
    }

    @Test
    @DisplayName("测试findByStatus - 成功返回指定状态的模型列表")
    void testFindByStatus_Success() {
        VideoApiModel activeModel = new VideoApiModel();
        activeModel.setId(2L);
        activeModel.setModelName("Active Model");
        activeModel.setModelCode("active-model");
        activeModel.setStatus(1);

        when(modelMapper.findByStatus(1)).thenReturn(Arrays.asList(testModel, activeModel));

        List<VideoApiModelResponseDTO> result = modelService.findByStatus(1);

        assertNotNull(result);
        assertEquals(2, result.size());
        verify(modelMapper, times(1)).findByStatus(1);
    }
}
