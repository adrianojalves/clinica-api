package br.com.ajasoftware.clinica.domain.dto.relatorio.repasse;

import java.math.BigDecimal;

public record RepasseProcedureItemDTO(
        String procedureName,
        String doctorName,
        BigDecimal price,
        BigDecimal priceCard,
        BigDecimal transferValue,
        BigDecimal transferValueCard
) {
    private static BigDecimal safe(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    public BigDecimal totalProcedurePrice() {
        return safe(price).add(safe(priceCard));
    }

    public BigDecimal totalProcedureTransfer() {
        return safe(transferValue).add(safe(transferValueCard));
    }
}
