package br.com.ajasoftware.clinica.domain.dto.relatorio.client;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ClientReportItemDTO(
        Long id,
        String name,
        LocalDate birthDate,
        LocalDateTime firstAppointmentDate,
        LocalDateTime lastAppointmentDate
) {}
