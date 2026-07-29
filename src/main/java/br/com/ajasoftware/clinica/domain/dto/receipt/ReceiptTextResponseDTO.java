package br.com.ajasoftware.clinica.domain.dto.receipt;

import br.com.ajasoftware.clinica.domain.entity.receipt.ReceiptText;

/**
 * DTO for returning receipt text data.
 */
public record ReceiptTextResponseDTO(
        Long id,
        String text
) {
    public ReceiptTextResponseDTO(ReceiptText receiptText) {
        this(receiptText.getId(), receiptText.getText());
    }
}
