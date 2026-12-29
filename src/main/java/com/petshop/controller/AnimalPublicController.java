package com.petshop.controller;

import com.petshop.domain.dto.AnimalDTO;
import com.petshop.service.AnimalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Employee-facing animal registration and lookup. */
@RestController
@RequestMapping("/api/employee/animals")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class AnimalPublicController {

    private final AnimalService animalService;

    @PostMapping
    public ResponseEntity<AnimalDTO> createAnimal(@Valid @RequestBody AnimalDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(AnimalService.convertToDTO(animalService.createAnimal(dto)));
    }

    @GetMapping
    public List<AnimalDTO> getAllAnimals() {
        return animalService.getAllAnimalsDTO();
    }

    @GetMapping("/{id}")
    public AnimalDTO getAnimalById(@PathVariable Long id) {
        return AnimalService.convertToDTO(animalService.getAnimalById(id));
    }

    @GetMapping("/tutor/{tutorId}")
    public List<AnimalDTO> getAnimalsByTutor(@PathVariable Long tutorId) {
        return animalService.getAnimalsByTutor(tutorId).stream()
                .map(AnimalService::convertToDTO)
                .toList();
    }
}
