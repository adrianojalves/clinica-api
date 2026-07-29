package br.com.ajasoftware.clinica.service.receipt;

import br.com.ajasoftware.clinica.domain.dto.receipt.ReceiptTextRequestDTO;
import br.com.ajasoftware.clinica.domain.dto.receipt.ReceiptTextResponseDTO;
import br.com.ajasoftware.clinica.domain.entity.receipt.ReceiptText;
import br.com.ajasoftware.clinica.repository.ReceiptTextRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Service layer to handle business logic for the singleton ReceiptText entity.
 */
@Service
@RequiredArgsConstructor
public class ReceiptTextService {

    private final ReceiptTextRepository receiptTextRepository;

    /**
     * Retrieves the singleton receipt text (always ID 0).
     */
    @Transactional(readOnly = true)
    public ReceiptTextResponseDTO getReceiptText() {
        ReceiptText receiptText = receiptTextRepository.findById(0L)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Texto do recibo não encontrado no sistema."));
        return new ReceiptTextResponseDTO(receiptText);
    }

    /**
     * Updates (or creates if missing) the singleton receipt text.
     */
    @Transactional
    public ReceiptTextResponseDTO updateReceiptText(ReceiptTextRequestDTO data) {
        ReceiptText receiptText = receiptTextRepository.findById(0L)
                .orElseGet(() -> {
                    ReceiptText newText = new ReceiptText();
                    newText.setId(0L);
                    return newText;
                });
        receiptText.setText(data.text());
        receiptTextRepository.save(receiptText);
        return new ReceiptTextResponseDTO(receiptText);
    }
}
