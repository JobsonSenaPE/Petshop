package com.petshop.domain.dto;

import com.petshop.domain.enums.EmployeeRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeUpdateDTO {

    @NotBlank(message = "Email é obrigatório")
    @Email(message = "Email inválido")
    @Size(max = 255, message = "Email deve ter no máximo 255 caracteres")
    private String email;

    @NotBlank(message = "Nome é obrigatório")
    @Size(min = 3, max = 120, message = "Nome deve ter entre 3 e 120 caracteres")
    private String fullName;

    @NotBlank(message = "Departamento é obrigatório")
    @Size(max = 60, message = "Departamento deve ter no máximo 60 caracteres")
    private String department;

    @NotNull(message = "Perfil é obrigatório")
    private EmployeeRole role;

    @NotNull(message = "Situação do funcionário é obrigatória")
    private Boolean enabled;
}
