package br.com.ajasoftware.clinica.service.qrcode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QrCodeServiceTest {

    private final QrCodeService qrCodeService = new QrCodeService();

    @Test
    @DisplayName("Should generate valid QR Code PNG bytes")
    void shouldGenerateQrCodePng() {
        byte[] bytes = qrCodeService.generateQrCodePng("https://example.com/validar", 150, 150);

        assertNotNull(bytes);
        assertTrue(bytes.length > 0);
        // PNG header check: 0x89 'P' 'N' 'G'
        assertEquals((byte) 0x89, bytes[0]);
        assertEquals((byte) 'P', bytes[1]);
        assertEquals((byte) 'N', bytes[2]);
        assertEquals((byte) 'G', bytes[3]);
    }

    @Test
    @DisplayName("Should generate valid QR Code Base64 data URI")
    void shouldGenerateQrCodeBase64() {
        String base64 = qrCodeService.generateQrCodeBase64("https://example.com/validar", 150, 150);

        assertNotNull(base64);
        assertTrue(base64.startsWith("data:image/png;base64,"));
        assertTrue(base64.length() > 50);
    }
}
