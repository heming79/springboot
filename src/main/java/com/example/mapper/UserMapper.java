package com.example.mapper;

import com.example.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface UserMapper {

    List<User> findAll();

    Optional<User> findById(@Param("id") Long id);

    Optional<User> findByUsername(@Param("username") String username);

    void insert(User user);

    void update(User user);

    void deleteById(@Param("id") Long id);

    boolean existsByUsername(@Param("username") String username);

    List<User> findByStatus(@Param("status") Integer status);
}
