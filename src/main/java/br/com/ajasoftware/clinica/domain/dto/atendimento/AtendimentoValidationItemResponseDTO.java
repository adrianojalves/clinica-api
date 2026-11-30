package br.com.ajasoftware.clinica.domain.dto.atendimento;

public record AtendimentoValidationItemResponseDTO(
        Long procedureId,
        String procedureName,
        String doctorName
) {}
