package com.example.mapper;

import com.example.entity.VideoApiModel;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Optional;

@Mapper
public interface VideoApiModelMapper {

    List<VideoApiModel> findAll();

    Optional<VideoApiModel> findById(@Param("id") Long id);

    Optional<VideoApiModel> findByModelCode(@Param("modelCode") String modelCode);

    void insert(VideoApiModel model);

    void update(VideoApiModel model);

    void deleteById(@Param("id") Long id);

    boolean existsByModelCode(@Param("modelCode") String modelCode);

    List<VideoApiModel> findByStatus(@Param("status") Integer status);
}
