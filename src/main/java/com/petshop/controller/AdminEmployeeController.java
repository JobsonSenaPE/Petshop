package com.petshop.controller;

import com.petshop.domain.dto.AnimalDTO;
import com.petshop.domain.dto.EmployeeRequestDTO;
import com.petshop.domain.dto.EmployeeResponseDTO;
import com.petshop.domain.dto.EmployeeUpdateDTO;
import com.petshop.domain.dto.PasswordResetDTO;
import com.petshop.domain.dto.TutorDTO;
import com.petshop.service.AnimalService;
import com.petshop.service.EmployeeService;
import com.petshop.service.TutorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminEmployeeController {

    private final TutorService tutorService;
    private final AnimalService animalService;
    private final EmployeeService employeeService;

    @GetMapping("/tutors")
    public List<TutorDTO> getAllTutors() {
        return tutorService.getAllTutorsDTO();
    }

    @GetMapping("/tutors/{id}")
    public TutorDTO getTutorById(@PathVariable Long id) {
        return TutorService.convertToDTO(tutorService.getTutorById(id));
    }

    @PutMapping("/tutors/{id}")
    public TutorDTO updateTutor(@PathVariable Long id, @Valid @RequestBody TutorDTO dto) {
        return TutorService.convertToDTO(tutorService.updateTutor(id, dto));
    }

    @DeleteMapping("/tutors/{id}")
    public ResponseEntity<Void> deleteTutor(@PathVariable Long id) {
        tutorService.deleteTutor(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/animals")
    public List<AnimalDTO> getAllAnimals() {
        return animalService.getAllAnimalsDTO();
    }

    @GetMapping("/animals/{id}")
    public AnimalDTO getAnimalById(@PathVariable Long id) {
        return AnimalService.convertToDTO(animalService.getAnimalById(id));
    }

    @GetMapping("/tutors/{tutorId}/animals")
    public List<AnimalDTO> getAnimalsByTutor(@PathVariable Long tutorId) {
        return animalService.getAnimalsByTutor(tutorId).stream()
                .map(AnimalService::convertToDTO)
                .toList();
    }

    @PutMapping("/animals/{id}")
    public AnimalDTO updateAnimal(@PathVariable Long id, @Valid @RequestBody AnimalDTO dto) {
        return AnimalService.convertToDTO(animalService.updateAnimal(id, dto));
    }

    @DeleteMapping("/animals/{id}")
    public ResponseEntity<Void> deleteAnimal(@PathVariable Long id) {
        animalService.deleteAnimal(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/employees")
    public List<EmployeeResponseDTO> getAllEmployees() {
        return employeeService.getAllEmployeesDTO();
    }

    @PostMapping("/employees")
    public ResponseEntity<EmployeeResponseDTO> createEmployee(@Valid @RequestBody EmployeeRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(EmployeeService.convertToDTO(employeeService.createEmployee(dto)));
    }

    @PutMapping("/employees/{id}")
    public EmployeeResponseDTO updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody EmployeeUpdateDTO dto,
            Authentication authentication) {
        return EmployeeService.convertToDTO(
                employeeService.updateEmployee(id, dto, authentication.getName()));
    }

    @PutMapping("/employees/{id}/password")
    public ResponseEntity<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody PasswordResetDTO dto) {
        employeeService.resetPassword(id, dto.getNewPassword());
        return ResponseEntity.noContent().build();
    }
}
