package br.com.ajasoftware.clinica.controller.atendimento;

import br.com.ajasoftware.clinica.domain.dto.atendimento.AtendimentoValidationResponseDTO;
import br.com.ajasoftware.clinica.service.atendimento.AtendimentoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/public/atendimentos/validar")
@RequiredArgsConstructor
@Tag(name = "Validação Pública de Atendimentos", description = "Endpoints públicos para verificação e autenticação de guias e encaminhamentos")
public class AtendimentoValidationController {

    private final AtendimentoService atendimentoService;

    @GetMapping("/{identifier}")
    @Operation(summary = "Valida um encaminhamento por token UUID ou código de autenticação")
    public ResponseEntity<AtendimentoValidationResponseDTO> validateByIdentifier(
            @PathVariable String identifier) {
        return ResponseEntity.ok(atendimentoService.validateEncaminhamento(identifier));
    }

    @GetMapping
    @Operation(summary = "Valida um encaminhamento via query param (token ou codigo)")
    public ResponseEntity<AtendimentoValidationResponseDTO> validateByQuery(
            @RequestParam(required = false) String token,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String identifier) {
        String target = token != null && !token.isBlank() ? token
                : (code != null && !code.isBlank() ? code : identifier);
        return ResponseEntity.ok(atendimentoService.validateEncaminhamento(target));
    }
}
