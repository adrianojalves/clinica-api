package br.com.ajasoftware.clinica.domain.dto.receipt;

import jakarta.validation.constraints.NotBlank;

/**
 * DTO for validating receipt text requests.
 */
public record ReceiptTextRequestDTO(
        @NotBlank(message = "O texto do recibo não pode estar em branco.")
        String text
) {
}
