package br.com.ajasoftware.clinica.domain.entity.receipt;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

/**
 * Enum representing the tags that can be used in the receipt text.
 */
@Getter
public enum ReceiptTag {
    VALOR_TOTAL("valor_total"),
    DATA("data"),
    NOME_CLIENTE("nome_cliente"),
    NOME_EMPRESA("nome_empresa"),
    NOME_EXTENSO("nome_extenso");

    @JsonValue
    private final String value;

    ReceiptTag(String value) {
        this.value = value;
    }

    /**
     * Helper to get the tag placeholder format, e.g. {valor_total}
     */
    public String getPlaceholder() {
        return "{" + value + "}";
    }
}
