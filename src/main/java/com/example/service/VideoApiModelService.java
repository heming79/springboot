package com.example.service;

import com.example.dto.VideoApiModelDTO;
import com.example.dto.VideoApiModelResponseDTO;
import com.example.entity.VideoApiModel;
import com.example.exception.DuplicateResourceException;
import com.example.exception.ResourceNotFoundException;
import com.example.mapper.VideoApiModelMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class VideoApiModelService {

    private static final String MODEL_CACHE_PREFIX = "video_model:";
    private static final long CACHE_TTL = 30;

    private final VideoApiModelMapper modelMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    public VideoApiModelService(VideoApiModelMapper modelMapper, RedisTemplate<String, Object> redisTemplate) {
        this.modelMapper = modelMapper;
        this.redisTemplate = redisTemplate;
    }

    public List<VideoApiModelResponseDTO> findAll() {
        return modelMapper.findAll().stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    public VideoApiModelResponseDTO findById(Long id) {
        String cacheKey = MODEL_CACHE_PREFIX + id;
        VideoApiModel cachedModel = (VideoApiModel) redisTemplate.opsForValue().get(cacheKey);

        if (cachedModel != null) {
            return toResponseDTO(cachedModel);
        }

        VideoApiModel model = modelMapper.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Video API Model not found with id: " + id));

        redisTemplate.opsForValue().set(cacheKey, model, CACHE_TTL, TimeUnit.MINUTES);
        return toResponseDTO(model);
    }

    public VideoApiModelResponseDTO findByModelCode(String modelCode) {
        String cacheKey = MODEL_CACHE_PREFIX + "code:" + modelCode;
        VideoApiModel cachedModel = (VideoApiModel) redisTemplate.opsForValue().get(cacheKey);

        if (cachedModel != null) {
            return toResponseDTO(cachedModel);
        }

        VideoApiModel model = modelMapper.findByModelCode(modelCode)
                .orElseThrow(() -> new ResourceNotFoundException("Video API Model not found with code: " + modelCode));

        redisTemplate.opsForValue().set(cacheKey, model, CACHE_TTL, TimeUnit.MINUTES);
        return toResponseDTO(model);
    }

    @Transactional
    public VideoApiModelResponseDTO create(VideoApiModelDTO dto) {
        if (modelMapper.existsByModelCode(dto.getModelCode())) {
            throw new DuplicateResourceException("Model code already exists: " + dto.getModelCode());
        }

        VideoApiModel model = toEntity(dto);
        modelMapper.insert(model);

        return toResponseDTO(model);
    }

    @Transactional
    public VideoApiModelResponseDTO update(Long id, VideoApiModelDTO dto) {
        VideoApiModel existingModel = modelMapper.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Video API Model not found with id: " + id));

        if (!existingModel.getModelCode().equals(dto.getModelCode())
                && modelMapper.existsByModelCode(dto.getModelCode())) {
            throw new DuplicateResourceException("Model code already exists: " + dto.getModelCode());
        }

        existingModel.setModelName(dto.getModelName());
        existingModel.setModelCode(dto.getModelCode());
        existingModel.setDescription(dto.getDescription());
        existingModel.setApiUrl(dto.getApiUrl());
        existingModel.setApiKey(dto.getApiKey());
        existingModel.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        existingModel.setConfig(dto.getConfig());

        modelMapper.update(existingModel);

        String cacheKey = MODEL_CACHE_PREFIX + id;
        redisTemplate.delete(cacheKey);
        redisTemplate.delete(MODEL_CACHE_PREFIX + "code:" + existingModel.getModelCode());

        return toResponseDTO(existingModel);
    }

    @Transactional
    public void delete(Long id) {
        VideoApiModel model = modelMapper.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Video API Model not found with id: " + id));

        modelMapper.deleteById(id);

        String cacheKey = MODEL_CACHE_PREFIX + id;
        redisTemplate.delete(cacheKey);
        redisTemplate.delete(MODEL_CACHE_PREFIX + "code:" + model.getModelCode());
    }

    public List<VideoApiModelResponseDTO> findByStatus(Integer status) {
        return modelMapper.findByStatus(status).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    private VideoApiModel toEntity(VideoApiModelDTO dto) {
        VideoApiModel model = new VideoApiModel();
        model.setModelName(dto.getModelName());
        model.setModelCode(dto.getModelCode());
        model.setDescription(dto.getDescription());
        model.setApiUrl(dto.getApiUrl());
        model.setApiKey(dto.getApiKey());
        model.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        model.setConfig(dto.getConfig());
        return model;
    }

    private VideoApiModelResponseDTO toResponseDTO(VideoApiModel model) {
        VideoApiModelResponseDTO dto = new VideoApiModelResponseDTO();
        dto.setId(model.getId());
        dto.setModelName(model.getModelName());
        dto.setModelCode(model.getModelCode());
        dto.setDescription(model.getDescription());
        dto.setApiUrl(model.getApiUrl());
        dto.setStatus(model.getStatus());
        dto.setConfig(model.getConfig());
        dto.setCreatedAt(model.getCreatedAt());
        dto.setUpdatedAt(model.getUpdatedAt());
        return dto;
    }
}
