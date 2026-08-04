package br.com.ajasoftware.clinica.controller.relatorio.client;

import br.com.ajasoftware.clinica.domain.dto.relatorio.client.ClientReportFilter;
import br.com.ajasoftware.clinica.service.relatorio.client.ClientReportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/clinica/clients/relatorios")
@RequiredArgsConstructor
public class ClientRelatorioController {

    private final ClientReportService reportService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<byte[]> generate(@Valid ClientReportFilter filter) {
        byte[] pdf = reportService.generate(filter);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=relatorio-clientes.pdf")
                .body(pdf);
    }
}
