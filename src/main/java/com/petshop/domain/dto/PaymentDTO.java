package com.petshop.domain.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import com.petshop.domain.enums.PaymentMethod;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentDTO {

    @NotNull(message = "ID do agendamento é obrigatório")
    private Long appointmentId;

    @NotNull(message = "Forma de pagamento é obrigatória")
    private PaymentMethod paymentMethod;


    @DecimalMin(value = "0.0", message = "Desconto não pode ser negativo")
    @Digits(integer = 10, fraction = 2, message = "Desconto inválido")
    @Builder.Default
    private BigDecimal discount = BigDecimal.ZERO;

    @Size(max = 500, message = "Observações devem ter no máximo 500 caracteres")
    private String notes;
}
