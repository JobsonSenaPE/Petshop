package com.petshop.service;

import com.petshop.domain.dto.TutorDTO;
import com.petshop.domain.entity.Tutor;
import com.petshop.exception.DuplicateResourceException;
import com.petshop.exception.EntityNotFoundException;
import com.petshop.repository.AppointmentRepository;
import com.petshop.repository.TutorRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class TutorService {

    private final TutorRepository tutorRepository;
    private final AppointmentRepository appointmentRepository;

    public Tutor createTutor(TutorDTO dto) {
        String cpf = normalizeCpf(dto.getCpf());
        String phone = normalizePhone(dto.getPhone());
        String email = normalizeEmail(dto.getEmail());
        validateCpf(cpf);
        validateUnique(cpf, email, null);

        Tutor tutor = Tutor.builder()
                .name(dto.getName().trim())
                .cpf(cpf)
                .phone(phone)
                .email(email)
                .build();
        return tutorRepository.save(tutor);
    }

    public Tutor updateTutor(Long id, TutorDTO dto) {
        Tutor tutor = getTutorById(id);
        String cpf = normalizeCpf(dto.getCpf());
        String phone = normalizePhone(dto.getPhone());
        String email = dto.getEmail() == null ? tutor.getEmail() : normalizeEmail(dto.getEmail());
        validateCpf(cpf);
        validateUnique(cpf, email, id);

        tutor.setName(dto.getName().trim());
        tutor.setCpf(cpf);
        tutor.setPhone(phone);
        tutor.setEmail(email);
        return tutorRepository.save(tutor);
    }

    @Transactional(readOnly = true)
    public Tutor getTutorById(Long id) {
        return tutorRepository.findById(id)
                .orElseThrow(() -> EntityNotFoundException.tutorNotFound(id));
    }

    @Transactional(readOnly = true)
    public Tutor getTutorByCpf(String cpf) {
        String normalized = normalizeCpf(cpf);
        return tutorRepository.findByCpf(normalized)
                .orElseThrow(() -> new EntityNotFoundException("Tutor não encontrado com CPF: " + normalized));
    }

    @Transactional(readOnly = true)
    public List<Tutor> getAllTutors() {
        return tutorRepository.findAllByOrderByNameAsc();
    }

    public void deleteTutor(Long id) {
        Tutor tutor = getTutorById(id);
        if (appointmentRepository.existsByTutorId(id)) {
            throw new IllegalStateException("Tutor possui agendamentos e não pode ser excluído; o histórico deve ser preservado.");
        }
        tutorRepository.delete(tutor);
    }

    @Transactional(readOnly = true)
    public List<TutorDTO> getAllTutorsDTO() {
        return getAllTutors().stream().map(TutorService::convertToDTO).toList();
    }

    public static TutorDTO convertToDTO(Tutor tutor) {
        return TutorDTO.builder()
                .id(tutor.getId())
                .name(tutor.getName())
                .cpf(tutor.getCpf())
                .phone(tutor.getPhone())
                .email(tutor.getEmail())
                .build();
    }

    private void validateUnique(String cpf, String email, Long currentId) {
        tutorRepository.findByCpf(cpf)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Já existe um tutor cadastrado com este CPF.");
                });
        if (email != null) {
            tutorRepository.findByEmail(email)
                    .filter(existing -> !existing.getId().equals(currentId))
                    .ifPresent(existing -> {
                        throw new DuplicateResourceException("Já existe um tutor cadastrado com este email.");
                    });
        }
    }

    static String normalizeCpf(String cpf) {
        return cpf == null ? null : cpf.replaceAll("\\D", "");
    }

    static String normalizePhone(String phone) {
        String digits = phone == null ? "" : phone.replaceAll("\\D", "");
        if (digits.startsWith("55") && digits.length() > 11) {
            digits = digits.substring(2);
        }
        if (digits.length() < 10 || digits.length() > 11) {
            throw new IllegalArgumentException("Telefone deve conter DDD e 10 ou 11 dígitos.");
        }
        return digits;
    }

    static String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static void validateCpf(String cpf) {
        if (cpf == null || !cpf.matches("\\d{11}") || cpf.chars().distinct().count() == 1) {
            throw new IllegalArgumentException("CPF inválido.");
        }
        int first = calculateCpfDigit(cpf, 9, 10);
        int second = calculateCpfDigit(cpf, 10, 11);
        if (first != Character.getNumericValue(cpf.charAt(9))
                || second != Character.getNumericValue(cpf.charAt(10))) {
            throw new IllegalArgumentException("CPF inválido.");
        }
    }

    private static int calculateCpfDigit(String cpf, int length, int initialWeight) {
        int sum = 0;
        for (int i = 0; i < length; i++) {
            sum += Character.getNumericValue(cpf.charAt(i)) * (initialWeight - i);
        }
        int digit = 11 - (sum % 11);
        return digit >= 10 ? 0 : digit;
    }
}
