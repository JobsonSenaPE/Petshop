package com.petshop.controller;

import com.petshop.domain.dto.TutorDTO;
import com.petshop.service.TutorService;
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

/** Employee-facing tutor registration and lookup used at the front desk. */
@RestController
@RequestMapping("/api/employee/tutors")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class TutorPublicController {

    private final TutorService tutorService;

    @PostMapping
    public ResponseEntity<TutorDTO> registerTutor(@Valid @RequestBody TutorDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(TutorService.convertToDTO(tutorService.createTutor(dto)));
    }

    @GetMapping
    public List<TutorDTO> getAllTutors() {
        return tutorService.getAllTutorsDTO();
    }

    @GetMapping("/{id}")
    public TutorDTO getTutorById(@PathVariable Long id) {
        return TutorService.convertToDTO(tutorService.getTutorById(id));
    }

    @GetMapping("/search/cpf/{cpf}")
    public TutorDTO getTutorByCpf(@PathVariable String cpf) {
        return TutorService.convertToDTO(tutorService.getTutorByCpf(cpf));
    }
}
