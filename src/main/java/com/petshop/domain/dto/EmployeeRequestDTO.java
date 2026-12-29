package com.petshop.domain.dto;

import com.petshop.domain.enums.EmployeeRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class EmployeeRequestDTO {

    @NotBlank(message = "Usuário é obrigatório")
    @Size(min = 3, max = 60, message = "Usuário deve ter entre 3 e 60 caracteres")
    @Pattern(regexp = "^[A-Za-z0-9._-]+$", message = "Usuário deve conter apenas letras, números, ponto, hífen ou sublinhado")
    private String username;

    @NotBlank(message = "Email é obrigatório")
    @Email(message = "Email inválido")
    @Size(max = 255, message = "Email deve ter no máximo 255 caracteres")
    private String email;

    @NotBlank(message = "Senha é obrigatória")
    @Size(min = 8, max = 72, message = "Senha deve ter entre 8 e 72 caracteres")
    private String password;

    @NotBlank(message = "Nome é obrigatório")
    @Size(min = 3, max = 120, message = "Nome deve ter entre 3 e 120 caracteres")
    private String fullName;

    @NotBlank(message = "Departamento é obrigatório")
    @Size(max = 60, message = "Departamento deve ter no máximo 60 caracteres")
    private String department;

    @NotNull(message = "Perfil é obrigatório")
    private EmployeeRole role;
}
