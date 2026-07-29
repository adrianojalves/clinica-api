package br.com.ajasoftware.clinica.domain.entity.receipt;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Entity representing the singleton receipt text.
 * The ID is always 0.
 */
@Entity
@Table(name = "table_texto_recibo")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReceiptText {

    @Id
    private Long id = 0L;

    @Column(name = "texto", nullable = false, columnDefinition = "TEXT")
    private String text;
}
