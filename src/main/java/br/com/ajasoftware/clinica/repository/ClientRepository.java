package br.com.ajasoftware.clinica.repository;

import br.com.ajasoftware.clinica.domain.entity.client.Client;
import br.com.ajasoftware.clinica.domain.filter.client.ClientFilter;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface ClientRepository extends JpaRepository<Client, Long> {

    /**
     * Finds a client by their unique SHA-256 CPF hash.
     */
    Optional<Client> findByCpfHash(String cpfHash);

    /**
     * Dynamic search with filters.
     * Note: We don't filter by encrypted fields (CPF/RG) directly in SQL.
     */
    @Query("""
       SELECT c FROM Client c 
       WHERE (:#{#filter.id} IS NULL OR c.id = :#{#filter.id})
       AND (:#{#filter.name} IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :#{#filter.name}, '%')))
       AND (:#{#filter.status} IS NULL OR c.active = :#{#filter.status})
       AND (:#{#filter.cpf} IS NULL OR c.cpfHash = :#{#filter.cpf})        AND (
          ( :#{#filter.birthDateStartMonthDay} IS NULL AND :#{#filter.birthDateEndMonthDay} IS NULL ) OR
          ( :#{#filter.birthDateStartMonthDay} IS NOT NULL AND :#{#filter.birthDateEndMonthDay} IS NULL AND
            MONTH(c.birthDate) * 100 + DAY(c.birthDate) >= :#{#filter.birthDateStartMonthDay} ) OR
          ( :#{#filter.birthDateStartMonthDay} IS NULL AND :#{#filter.birthDateEndMonthDay} IS NOT NULL AND
            MONTH(c.birthDate) * 100 + DAY(c.birthDate) <= :#{#filter.birthDateEndMonthDay} ) OR
          ( :#{#filter.birthDateStartMonthDay} IS NOT NULL AND :#{#filter.birthDateEndMonthDay} IS NOT NULL AND (
              ( :#{#filter.birthDateStartMonthDay} <= :#{#filter.birthDateEndMonthDay} AND
                MONTH(c.birthDate) * 100 + DAY(c.birthDate) >= :#{#filter.birthDateStartMonthDay} AND
                MONTH(c.birthDate) * 100 + DAY(c.birthDate) <= :#{#filter.birthDateEndMonthDay} ) OR
              ( :#{#filter.birthDateStartMonthDay} > :#{#filter.birthDateEndMonthDay} AND
                ( MONTH(c.birthDate) * 100 + DAY(c.birthDate) >= :#{#filter.birthDateStartMonthDay} OR
                  MONTH(c.birthDate) * 100 + DAY(c.birthDate) <= :#{#filter.birthDateEndMonthDay} ) )
            )
          )
        )
       """)
    Page<Client> findWithFilter(@Param("filter") ClientFilter filter, Pageable pageable);

    @Query("""
       SELECT c FROM Client c 
       WHERE (:#{#filter.id} IS NULL OR c.id = :#{#filter.id})
       AND (:#{#filter.name} IS NULL OR LOWER(c.name) LIKE LOWER(CONCAT('%', :#{#filter.name}, '%')))
       AND (:#{#filter.status} IS NULL OR c.active = :#{#filter.status})
       AND (:#{#filter.cpf} IS NULL OR c.cpfHash = :#{#filter.cpf}) 
       AND (
         ( :#{#filter.birthDateStartMonthDay} IS NULL AND :#{#filter.birthDateEndMonthDay} IS NULL ) OR
         ( :#{#filter.birthDateStartMonthDay} IS NOT NULL AND :#{#filter.birthDateEndMonthDay} IS NULL AND
           MONTH(c.birthDate) * 100 + DAY(c.birthDate) >= :#{#filter.birthDateStartMonthDay} ) OR
         ( :#{#filter.birthDateStartMonthDay} IS NULL AND :#{#filter.birthDateEndMonthDay} IS NOT NULL AND
           MONTH(c.birthDate) * 100 + DAY(c.birthDate) <= :#{#filter.birthDateEndMonthDay} ) OR
         ( :#{#filter.birthDateStartMonthDay} IS NOT NULL AND :#{#filter.birthDateEndMonthDay} IS NOT NULL AND (
             ( :#{#filter.birthDateStartMonthDay} <= :#{#filter.birthDateEndMonthDay} AND
               MONTH(c.birthDate) * 100 + DAY(c.birthDate) >= :#{#filter.birthDateStartMonthDay} AND
               MONTH(c.birthDate) * 100 + DAY(c.birthDate) <= :#{#filter.birthDateEndMonthDay} ) OR
             ( :#{#filter.birthDateStartMonthDay} > :#{#filter.birthDateEndMonthDay} AND
               ( MONTH(c.birthDate) * 100 + DAY(c.birthDate) >= :#{#filter.birthDateStartMonthDay} OR
                 MONTH(c.birthDate) * 100 + DAY(c.birthDate) <= :#{#filter.birthDateEndMonthDay} ) )
           )
         )
       )
       ORDER BY c.name
       """)
    List<Client> findListWithFilter(@Param("filter") ClientFilter filter);
}