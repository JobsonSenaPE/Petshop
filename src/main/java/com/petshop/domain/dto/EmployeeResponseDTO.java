package com.petshop.domain.dto;

import com.petshop.domain.enums.EmployeeRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeResponseDTO {
    private Long id;
    private String username;
    private String email;
    private String fullName;
    private String department;
    private EmployeeRole role;
    private Boolean enabled;
}
