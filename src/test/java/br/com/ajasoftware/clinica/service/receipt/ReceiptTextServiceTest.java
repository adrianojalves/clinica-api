package br.com.ajasoftware.clinica.service.receipt;

import br.com.ajasoftware.clinica.domain.dto.receipt.ReceiptTextRequestDTO;
import br.com.ajasoftware.clinica.domain.dto.receipt.ReceiptTextResponseDTO;
import br.com.ajasoftware.clinica.domain.entity.receipt.ReceiptText;
import br.com.ajasoftware.clinica.repository.ReceiptTextRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReceiptTextServiceTest {

    @Mock
    private ReceiptTextRepository receiptTextRepository;

    @InjectMocks
    private ReceiptTextService receiptTextService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("Should retrieve receipt text successfully when it exists")
    void shouldGetReceiptTextSuccessfully() {
        ReceiptText receiptText = new ReceiptText(0L, "Receipt text content");
        when(receiptTextRepository.findById(0L)).thenReturn(Optional.of(receiptText));

        ReceiptTextResponseDTO result = receiptTextService.getReceiptText();

        assertNotNull(result);
        assertEquals(0L, result.id());
        assertEquals("Receipt text content", result.text());
        verify(receiptTextRepository, times(1)).findById(0L);
    }

    @Test
    @DisplayName("Should throw ResponseStatusException when receipt text does not exist on get")
    void shouldThrowNotFoundWhenReceiptTextDoesNotExist() {
        when(receiptTextRepository.findById(0L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> receiptTextService.getReceiptText());
        verify(receiptTextRepository, times(1)).findById(0L);
    }

    @Test
    @DisplayName("Should update existing receipt text successfully")
    void shouldUpdateExistingReceiptTextSuccessfully() {
        ReceiptText receiptText = new ReceiptText(0L, "Old receipt text");
        when(receiptTextRepository.findById(0L)).thenReturn(Optional.of(receiptText));
        when(receiptTextRepository.save(any(ReceiptText.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReceiptTextRequestDTO request = new ReceiptTextRequestDTO("Updated receipt text");
        ReceiptTextResponseDTO result = receiptTextService.updateReceiptText(request);

        assertNotNull(result);
        assertEquals(0L, result.id());
        assertEquals("Updated receipt text", result.text());
        verify(receiptTextRepository, times(1)).findById(0L);
        verify(receiptTextRepository, times(1)).save(any(ReceiptText.class));
    }

    @Test
    @DisplayName("Should create receipt text on update when it does not exist")
    void shouldCreateReceiptTextOnUpdateWhenDoesNotExist() {
        when(receiptTextRepository.findById(0L)).thenReturn(Optional.empty());
        when(receiptTextRepository.save(any(ReceiptText.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ReceiptTextRequestDTO request = new ReceiptTextRequestDTO("New receipt text");
        ReceiptTextResponseDTO result = receiptTextService.updateReceiptText(request);

        assertNotNull(result);
        assertEquals(0L, result.id());
        assertEquals("New receipt text", result.text());
        verify(receiptTextRepository, times(1)).findById(0L);
        verify(receiptTextRepository, times(1)).save(any(ReceiptText.class));
    }
}
