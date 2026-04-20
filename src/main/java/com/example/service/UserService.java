package com.example.service;

import com.example.dto.UserDTO;
import com.example.dto.UserResponseDTO;
import com.example.entity.User;
import com.example.exception.DuplicateResourceException;
import com.example.exception.ResourceNotFoundException;
import com.example.mapper.UserMapper;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class UserService {

    private static final String USER_CACHE_PREFIX = "user:";
    private static final long CACHE_TTL = 30;

    private final UserMapper userMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    public UserService(UserMapper userMapper, RedisTemplate<String, Object> redisTemplate) {
        this.userMapper = userMapper;
        this.redisTemplate = redisTemplate;
    }

    public List<UserResponseDTO> findAll() {
        return userMapper.findAll().stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    public UserResponseDTO findById(Long id) {
        String cacheKey = USER_CACHE_PREFIX + id;
        User cachedUser = (User) redisTemplate.opsForValue().get(cacheKey);

        if (cachedUser != null) {
            return toResponseDTO(cachedUser);
        }

        User user = userMapper.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        redisTemplate.opsForValue().set(cacheKey, user, CACHE_TTL, TimeUnit.MINUTES);
        return toResponseDTO(user);
    }

    public UserResponseDTO findByUsername(String username) {
        User user = userMapper.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with username: " + username));
        return toResponseDTO(user);
    }

    @Transactional
    public UserResponseDTO create(UserDTO userDTO) {
        if (userMapper.existsByUsername(userDTO.getUsername())) {
            throw new DuplicateResourceException("Username already exists: " + userDTO.getUsername());
        }

        User user = toEntity(userDTO);
        user.setPassword(userDTO.getPassword());
        userMapper.insert(user);

        return toResponseDTO(user);
    }

    @Transactional
    public UserResponseDTO update(Long id, UserDTO userDTO) {
        User existingUser = userMapper.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));

        if (!existingUser.getUsername().equals(userDTO.getUsername())
                && userMapper.existsByUsername(userDTO.getUsername())) {
            throw new DuplicateResourceException("Username already exists: " + userDTO.getUsername());
        }

        existingUser.setUsername(userDTO.getUsername());
        if (userDTO.getPassword() != null && !userDTO.getPassword().isEmpty()) {
            existingUser.setPassword(userDTO.getPassword());
        }
        existingUser.setEmail(userDTO.getEmail());
        existingUser.setStatus(userDTO.getStatus() != null ? userDTO.getStatus() : 1);

        userMapper.update(existingUser);

        String cacheKey = USER_CACHE_PREFIX + id;
        redisTemplate.delete(cacheKey);

        return toResponseDTO(existingUser);
    }

    @Transactional
    public void delete(Long id) {
        if (userMapper.findById(id).isEmpty()) {
            throw new ResourceNotFoundException("User not found with id: " + id);
        }

        userMapper.deleteById(id);
        String cacheKey = USER_CACHE_PREFIX + id;
        redisTemplate.delete(cacheKey);
    }

    public List<UserResponseDTO> findByStatus(Integer status) {
        return userMapper.findByStatus(status).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    private User toEntity(UserDTO dto) {
        User user = new User();
        user.setUsername(dto.getUsername());
        user.setPassword(dto.getPassword());
        user.setEmail(dto.getEmail());
        user.setStatus(dto.getStatus() != null ? dto.getStatus() : 1);
        return user;
    }

    private UserResponseDTO toResponseDTO(User user) {
        UserResponseDTO dto = new UserResponseDTO();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setEmail(user.getEmail());
        dto.setStatus(user.getStatus());
        dto.setCreatedAt(user.getCreatedAt());
        dto.setUpdatedAt(user.getUpdatedAt());
        return dto;
    }
}
