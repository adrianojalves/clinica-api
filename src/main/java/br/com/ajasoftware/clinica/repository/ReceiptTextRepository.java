package br.com.ajasoftware.clinica.repository;

import br.com.ajasoftware.clinica.domain.entity.receipt.ReceiptText;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository interface for ReceiptText entity.
 */
public interface ReceiptTextRepository extends JpaRepository<ReceiptText, Long> {
}
