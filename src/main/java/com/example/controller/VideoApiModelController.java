package com.example.controller;

import com.example.dto.VideoApiModelDTO;
import com.example.dto.VideoApiModelResponseDTO;
import com.example.service.VideoApiModelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/video-models")
public class VideoApiModelController {

    private final VideoApiModelService modelService;

    public VideoApiModelController(VideoApiModelService modelService) {
        this.modelService = modelService;
    }

    @GetMapping
    public ResponseEntity<List<VideoApiModelResponseDTO>> getAllModels() {
        return ResponseEntity.ok(modelService.findAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<VideoApiModelResponseDTO> getModelById(@PathVariable Long id) {
        return ResponseEntity.ok(modelService.findById(id));
    }

    @GetMapping("/code/{modelCode}")
    public ResponseEntity<VideoApiModelResponseDTO> getModelByCode(@PathVariable String modelCode) {
        return ResponseEntity.ok(modelService.findByModelCode(modelCode));
    }

    @PostMapping
    public ResponseEntity<VideoApiModelResponseDTO> createModel(@Valid @RequestBody VideoApiModelDTO dto) {
        VideoApiModelResponseDTO createdModel = modelService.create(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdModel);
    }

    @PutMapping("/{id}")
    public ResponseEntity<VideoApiModelResponseDTO> updateModel(@PathVariable Long id, @Valid @RequestBody VideoApiModelDTO dto) {
        return ResponseEntity.ok(modelService.update(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteModel(@PathVariable Long id) {
        modelService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<VideoApiModelResponseDTO>> getModelsByStatus(@PathVariable Integer status) {
        return ResponseEntity.ok(modelService.findByStatus(status));
    }
}
