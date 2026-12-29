package com.petshop.controller;

import com.petshop.domain.dto.EmployeeResponseDTO;
import com.petshop.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/employee/auth")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class AuthController {

    private final EmployeeService employeeService;

    @GetMapping("/me")
    public EmployeeResponseDTO me(Authentication authentication) {
        return EmployeeService.convertToDTO(employeeService.getEmployeeByUsername(authentication.getName()));
    }
}
