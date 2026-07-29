package br.com.ajasoftware.clinica.controller.receipt;

import br.com.ajasoftware.clinica.domain.dto.receipt.ReceiptTextRequestDTO;
import br.com.ajasoftware.clinica.domain.dto.receipt.ReceiptTextResponseDTO;
import br.com.ajasoftware.clinica.service.receipt.ReceiptTextService;
import br.com.ajasoftware.clinica.domain.entity.receipt.ReceiptTag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Controller for managing the singleton receipt text.
 * Accessible only by ADMIN and CADASTROS roles.
 */
@RestController
@RequestMapping("/api/clinica/receipt-text")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'CADASTROS')")
public class ReceiptTextController {

    private final ReceiptTextService receiptTextService;

    /**
     * Retrieves the receipt text.
     */
    @GetMapping
    public ResponseEntity<ReceiptTextResponseDTO> get() {
        return ResponseEntity.ok(receiptTextService.getReceiptText());
    }

    /**
     * Updates the receipt text.
     */
    @PutMapping
    public ResponseEntity<ReceiptTextResponseDTO> update(@RequestBody @Valid ReceiptTextRequestDTO data) {
        return ResponseEntity.ok(receiptTextService.updateReceiptText(data));
    }

    /**
     * Retrieves the list of available tags that can be used in the receipt text.
     */
    @GetMapping("/tags")
    public ResponseEntity<ReceiptTag[]> getTags() {
        return ResponseEntity.ok(ReceiptTag.values());
    }
}
