package br.com.ajasoftware.clinica.domain.dto.atendimento;

import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoStatus;
import br.com.ajasoftware.clinica.domain.entity.atendimento.TurnoAtendimento;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record AtendimentoValidationResponseDTO(
        boolean valid,
        String validationCode,
        Long codigoGuia,
        Long atendimentoId,
        String pacienteNome,
        LocalDateTime dataEmissao,
        LocalDate dataConsultaExame,
        TurnoAtendimento turno,
        String clinicaNome,
        String clinicaCnpj,
        AtendimentoStatus status,
        String statusDescricao,
        List<AtendimentoValidationItemResponseDTO> itens,
        String mensagem
) {}
