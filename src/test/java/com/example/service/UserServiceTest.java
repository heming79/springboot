package com.example.service;

import com.example.dto.UserDTO;
import com.example.dto.UserResponseDTO;
import com.example.entity.User;
import com.example.exception.DuplicateResourceException;
import com.example.exception.ResourceNotFoundException;
import com.example.mapper.UserMapper;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private UserDTO testUserDTO;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(1L);
        testUser.setUsername("testuser");
        testUser.setPassword("password123");
        testUser.setEmail("test@example.com");
        testUser.setStatus(1);
        testUser.setCreatedAt(LocalDateTime.now());
        testUser.setUpdatedAt(LocalDateTime.now());

        testUserDTO = new UserDTO();
        testUserDTO.setUsername("newuser");
        testUserDTO.setPassword("newpassword");
        testUserDTO.setEmail("new@example.com");
        testUserDTO.setStatus(1);
    }

    @Test
    @DisplayName("测试findAll - 成功返回用户列表")
    void testFindAll_Success() {
        User user2 = new User();
        user2.setId(2L);
        user2.setUsername("user2");
        user2.setStatus(1);

        when(userMapper.findAll()).thenReturn(Arrays.asList(testUser, user2));

        List<UserResponseDTO> result = userService.findAll();

        assertNotNull(result);
        assertEquals(2, result.size());
        assertEquals("testuser", result.get(0).getUsername());
        assertEquals("user2", result.get(1).getUsername());
        verify(userMapper, times(1)).findAll();
    }

    @Test
    @DisplayName("测试findById - 缓存命中")
    void testFindById_CacheHit() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(eq("user:1"))).thenReturn(testUser);

        UserResponseDTO result = userService.findById(1L);

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        verify(userMapper, never()).findById(any());
    }

    @Test
    @DisplayName("测试findById - 缓存未命中，从数据库获取")
    void testFindById_CacheMiss() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(eq("user:1"))).thenReturn(null);
        when(userMapper.findById(1L)).thenReturn(Optional.of(testUser));

        UserResponseDTO result = userService.findById(1L);

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        verify(userMapper, times(1)).findById(1L);
        verify(redisTemplate, times(1)).opsForValue();
    }

    @Test
    @DisplayName("测试findById - 用户不存在")
    void testFindById_NotFound() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(eq("user:99"))).thenReturn(null);
        when(userMapper.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.findById(99L));
        verify(userMapper, times(1)).findById(99L);
    }

    @Test
    @DisplayName("测试findByUsername - 成功")
    void testFindByUsername_Success() {
        when(userMapper.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        UserResponseDTO result = userService.findByUsername("testuser");

        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        verify(userMapper, times(1)).findByUsername("testuser");
    }

    @Test
    @DisplayName("测试findByUsername - 用户不存在")
    void testFindByUsername_NotFound() {
        when(userMapper.findByUsername("nonexistent")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.findByUsername("nonexistent"));
    }

    @Test
    @DisplayName("测试create - 成功创建用户")
    void testCreate_Success() {
        when(userMapper.existsByUsername("newuser")).thenReturn(false);
        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(3L);
            return null;
        }).when(userMapper).insert(any(User.class));

        UserResponseDTO result = userService.create(testUserDTO);

        assertNotNull(result);
        assertEquals(3L, result.getId());
        assertEquals("newuser", result.getUsername());
        verify(userMapper, times(1)).existsByUsername("newuser");
        verify(userMapper, times(1)).insert(any(User.class));
    }

    @Test
    @DisplayName("测试create - 用户名已存在")
    void testCreate_DuplicateUsername() {
        when(userMapper.existsByUsername("newuser")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.create(testUserDTO));
        verify(userMapper, times(1)).existsByUsername("newuser");
        verify(userMapper, never()).insert(any());
    }

    @Test
    @DisplayName("测试update - 成功更新用户")
    void testUpdate_Success() {
        UserDTO updateDTO = new UserDTO();
        updateDTO.setUsername("updateduser");
        updateDTO.setPassword("newpassword");
        updateDTO.setEmail("updated@example.com");
        updateDTO.setStatus(1);

        when(userMapper.findById(1L)).thenReturn(Optional.of(testUser));
        when(userMapper.existsByUsername("updateduser")).thenReturn(false);

        UserResponseDTO result = userService.update(1L, updateDTO);

        assertNotNull(result);
        assertEquals("updateduser", result.getUsername());
        assertEquals("updated@example.com", result.getEmail());
        verify(userMapper, times(1)).update(any(User.class));
        verify(redisTemplate, times(1)).delete("user:1");
    }

    @Test
    @DisplayName("测试update - 用户名已被其他用户使用")
    void testUpdate_DuplicateUsername() {
        UserDTO updateDTO = new UserDTO();
        updateDTO.setUsername("otheruser");
        updateDTO.setStatus(1);

        when(userMapper.findById(1L)).thenReturn(Optional.of(testUser));
        when(userMapper.existsByUsername("otheruser")).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> userService.update(1L, updateDTO));
    }

    @Test
    @DisplayName("测试update - 用户不存在")
    void testUpdate_NotFound() {
        UserDTO updateDTO = new UserDTO();
        updateDTO.setUsername("updated");
        updateDTO.setStatus(1);

        when(userMapper.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.update(99L, updateDTO));
    }

    @Test
    @DisplayName("测试delete - 成功删除用户")
    void testDelete_Success() {
        when(userMapper.findById(1L)).thenReturn(Optional.of(testUser));

        userService.delete(1L);

        verify(userMapper, times(1)).deleteById(1L);
        verify(redisTemplate, times(1)).delete("user:1");
    }

    @Test
    @DisplayName("测试delete - 用户不存在")
    void testDelete_NotFound() {
        when(userMapper.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> userService.delete(99L));
        verify(userMapper, never()).deleteById(any());
    }

    @Test
    @DisplayName("测试findByStatus - 成功返回指定状态的用户列表")
    void testFindByStatus_Success() {
        User activeUser = new User();
        activeUser.setId(1L);
        activeUser.setUsername("active1");
        activeUser.setStatus(1);

        when(userMapper.findByStatus(1)).thenReturn(Arrays.asList(testUser, activeUser));

        List<UserResponseDTO> result = userService.findByStatus(1);

        assertNotNull(result);
        assertEquals(2, result.size());
        verify(userMapper, times(1)).findByStatus(1);
    }
}
