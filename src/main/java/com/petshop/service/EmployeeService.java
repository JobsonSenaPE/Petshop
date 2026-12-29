package com.petshop.service;

import com.petshop.domain.dto.EmployeeRequestDTO;
import com.petshop.domain.dto.EmployeeResponseDTO;
import com.petshop.domain.dto.EmployeeUpdateDTO;
import com.petshop.domain.entity.Employee;
import com.petshop.domain.enums.EmployeeRole;
import com.petshop.exception.DuplicateResourceException;
import com.petshop.exception.EntityNotFoundException;
import com.petshop.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;

    public Employee createEmployee(EmployeeRequestDTO dto) {
        String username = dto.getUsername().trim().toLowerCase(Locale.ROOT);
        String email = normalizeEmail(dto.getEmail());
        validateUnique(username, email, null);
        Employee employee = Employee.builder()
                .username(username)
                .email(email)
                .password(passwordEncoder.encode(dto.getPassword()))
                .fullName(dto.getFullName().trim())
                .department(normalizeDepartment(dto.getDepartment()))
                .role(dto.getRole())
                .enabled(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .accountNonExpired(true)
                .build();
        return employeeRepository.save(employee);
    }

    public Employee updateEmployee(Long id, EmployeeUpdateDTO dto, String currentUsername) {
        Employee employee = getEmployeeById(id);
        String email = normalizeEmail(dto.getEmail());
        validateUnique(employee.getUsername(), email, id);

        boolean removingAdminAccess = employee.getRole() == EmployeeRole.ADMIN
                && (dto.getRole() != EmployeeRole.ADMIN || !Boolean.TRUE.equals(dto.getEnabled()));
        if (removingAdminAccess && employeeRepository.countByRoleAndEnabledTrue(EmployeeRole.ADMIN) <= 1) {
            throw new IllegalStateException("Deve existir pelo menos um administrador ativo.");
        }
        if (employee.getUsername().equals(currentUsername) && !Boolean.TRUE.equals(dto.getEnabled())) {
            throw new IllegalStateException("Você não pode desativar o próprio usuário.");
        }

        employee.setEmail(email);
        employee.setFullName(dto.getFullName().trim());
        employee.setDepartment(normalizeDepartment(dto.getDepartment()));
        employee.setRole(dto.getRole());
        employee.setEnabled(dto.getEnabled());
        return employeeRepository.save(employee);
    }

    public void resetPassword(Long id, String newPassword) {
        Employee employee = getEmployeeById(id);
        employee.setPassword(passwordEncoder.encode(newPassword));
        employeeRepository.save(employee);
    }

    @Transactional(readOnly = true)
    public Employee getEmployeeById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> EntityNotFoundException.employeeNotFound(id));
    }

    @Transactional(readOnly = true)
    public Employee getEmployeeByUsername(String username) {
        return employeeRepository.findByUsername(username)
                .orElseThrow(() -> new EntityNotFoundException("Funcionário não encontrado: " + username));
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponseDTO> getAllEmployeesDTO() {
        return employeeRepository.findAllByOrderByFullNameAsc().stream()
                .map(EmployeeService::convertToDTO)
                .toList();
    }

    public static EmployeeResponseDTO convertToDTO(Employee employee) {
        return EmployeeResponseDTO.builder()
                .id(employee.getId())
                .username(employee.getUsername())
                .email(employee.getEmail())
                .fullName(employee.getFullName())
                .department(employee.getDepartment())
                .role(employee.getRole() == null ? EmployeeRole.EMPLOYEE : employee.getRole())
                .enabled(Boolean.TRUE.equals(employee.getEnabled()))
                .build();
    }

    private void validateUnique(String username, String email, Long currentId) {
        employeeRepository.findByUsername(username)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Já existe um funcionário com este usuário.");
                });
        employeeRepository.findByEmail(email)
                .filter(existing -> !existing.getId().equals(currentId))
                .ifPresent(existing -> {
                    throw new DuplicateResourceException("Já existe um funcionário com este email.");
                });
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    static String normalizeDepartment(String department) {
        String normalized = department.trim().toUpperCase(Locale.ROOT);
        return normalized.equals("VETERINARIO") ? "VETERINÁRIO" : normalized;
    }
}
