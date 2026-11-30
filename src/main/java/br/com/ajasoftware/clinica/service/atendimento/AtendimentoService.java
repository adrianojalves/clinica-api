package br.com.ajasoftware.clinica.service.atendimento;

import br.com.ajasoftware.clinica.domain.dto.atendimento.AtendimentoConsultaExameRequestDTO;
import br.com.ajasoftware.clinica.domain.dto.atendimento.AtendimentoRequestDTO;
import br.com.ajasoftware.clinica.domain.dto.atendimento.AtendimentoResponseDTO;
import br.com.ajasoftware.clinica.domain.dto.atendimento.AtendimentoValidationItemResponseDTO;
import br.com.ajasoftware.clinica.domain.dto.atendimento.AtendimentoValidationResponseDTO;
import br.com.ajasoftware.clinica.domain.entity.User;
import br.com.ajasoftware.clinica.domain.entity.atendimento.Atendimento;
import br.com.ajasoftware.clinica.domain.entity.log.Log;
import org.springframework.security.core.context.SecurityContextHolder;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoConsultaExame;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoPagamento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoStatus;
import br.com.ajasoftware.clinica.domain.entity.client.Client;
import br.com.ajasoftware.clinica.domain.entity.clinics.Clinic;
import br.com.ajasoftware.clinica.domain.entity.doctors.Doctor;
import br.com.ajasoftware.clinica.domain.entity.medical.procedures.MedicalProcedure;
import br.com.ajasoftware.clinica.domain.filter.atendimento.AtendimentoFilter;
import br.com.ajasoftware.clinica.exceptions.BusinessException;
import br.com.ajasoftware.clinica.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AtendimentoService {

    private final AtendimentoRepository atendimentoRepository;
    private final ClientRepository clientRepository;
    private final ClinicRepository clinicRepository;
    private final DoctorRepository doctorRepository;
    private final MedicalProcedureRepository medicalProcedureRepository;
    private final AtendimentoPagamentoRepository atendimentoPagamentoRepository;
    private final AtendimentoTotalsCalculator totalsCalculator;
    private final LogRepository logRepository;

    // -------------------------------------------------------------------------
    // Queries
    // -------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Page<AtendimentoResponseDTO> list(AtendimentoFilter filter, Pageable pageable) {
        return atendimentoRepository.findWithFilters(filter, pageable);
    }

    @Transactional(readOnly = true)
    public AtendimentoResponseDTO getById(Long id) {
        return new AtendimentoResponseDTO(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public AtendimentoValidationResponseDTO validateEncaminhamento(String identifier) {
        if (identifier == null || identifier.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Identificador para validação não informado.");
        }

        String cleanIdentifier = identifier.trim();
        Atendimento atendimento = atendimentoRepository.findForValidationByIdentifier(cleanIdentifier)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Guia ou atendimento não localizado para o código informado."));

        String statusDescricao = switch (atendimento.getStatus()) {
            case ENCAMINHADO -> "VÁLIDA / AUTÊNTICA";
            case ABERTO -> "EMITIDA COMO ORÇAMENTO";
        };

        boolean isValid = atendimento.getStatus() == AtendimentoStatus.ENCAMINHADO;
        String mensagem = isValid
                ? "Documento autêntico verificado com sucesso."
                : "Atenção: Este documento consta como ORÇAMENTO (Aberto) e não foi finalizado.";

        List<AtendimentoValidationItemResponseDTO> itens = atendimento.getItens().stream()
                .map(item -> new AtendimentoValidationItemResponseDTO(
                        item.getMedicalProcedure() != null ? item.getMedicalProcedure().getId() : null,
                        item.getMedicalProcedure() != null ? item.getMedicalProcedure().getName() : "—",
                        item.getDoctor() != null ? item.getDoctor().getName() : null
                ))
                .toList();

        return new AtendimentoValidationResponseDTO(
                isValid,
                atendimento.getValidationCode(),
                atendimento.getCodigoGuia(),
                atendimento.getId(),
                atendimento.getCliente() != null ? atendimento.getCliente().getName() : null,
                atendimento.getDataEmissao(),
                atendimento.getDataConsultaExame(),
                atendimento.getTurno(),
                atendimento.getClinica() != null ? atendimento.getClinica().getName() : null,
                atendimento.getClinica() != null ? atendimento.getClinica().getCnpj() : null,
                atendimento.getStatus(),
                statusDescricao,
                itens,
                mensagem
        );
    }

    // -------------------------------------------------------------------------
    // Commands
    // -------------------------------------------------------------------------

    @Transactional
    public AtendimentoResponseDTO create(AtendimentoRequestDTO data) {
        Atendimento atendimento = new Atendimento();
        atendimento.setUsuario((User) SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        applyHeader(atendimento, data);
        applyItems(atendimento, data.itens());
        totalsCalculator.recalculate(atendimento);
        atendimentoRepository.save(atendimento);
        return new AtendimentoResponseDTO(atendimento);
    }

    @Transactional
    public AtendimentoResponseDTO update(Long id, AtendimentoRequestDTO data) {
        Atendimento atendimento = findOrThrow(id);
        requireAberto(atendimento);

        applyHeader(atendimento, data);

        atendimento.getItens().clear();
        applyItems(atendimento, data.itens());
        totalsCalculator.recalculate(atendimento);

        return new AtendimentoResponseDTO(atendimento);
    }

    @Transactional
    public void delete(Long id) {
        Atendimento atendimento = findOrThrow(id);
        
        if (atendimento.getStatus() != AtendimentoStatus.ABERTO && atendimento.getStatus() != AtendimentoStatus.ENCAMINHADO) {
            throw new BusinessException(
                    "Este atendimento não pode ser excluído pois seu status é " +
                    atendimento.getStatus().name() + ".");
        }

        if (atendimento.getStatus() == AtendimentoStatus.ENCAMINHADO) {
            User loggedInUser = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            
            String clienteNome = atendimento.getCliente() != null ? atendimento.getCliente().getName() : "Não informado";
            String clinicaNome = atendimento.getClinica() != null ? atendimento.getClinica().getName() : "Não informada";
            
            java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy");
            String dataConsultaStr = atendimento.getDataConsultaExame() != null 
                    ? atendimento.getDataConsultaExame().format(formatter) 
                    : "Não informada";
            
            java.math.BigDecimal totalDinheiro = atendimento.getTotalPrice() != null ? atendimento.getTotalPrice() : java.math.BigDecimal.ZERO;
            java.math.BigDecimal totalCartao = atendimento.getTotalPriceCard() != null ? atendimento.getTotalPriceCard() : java.math.BigDecimal.ZERO;
            
            String logMessage = String.format(
                    "Atendimento ENCAMINHADO excluído - ID: %d | Cliente: %s | Clínica: %s | Data Consulta: %s | Valor Total (Dinheiro): R$ %,.2f | Valor Total (Cartão): R$ %,.2f",
                    atendimento.getId(),
                    clienteNome,
                    clinicaNome,
                    dataConsultaStr,
                    totalDinheiro,
                    totalCartao
            );
            
            Log log = new Log();
            log.setLog(logMessage);
            log.setUser(loggedInUser);
            logRepository.save(log);
        }

        atendimentoRepository.delete(atendimento);
    }

    @Transactional
    public AtendimentoResponseDTO finalizar(Long id) {
        Atendimento atendimento = findOrThrow(id);
        requireAberto(atendimento);

        List<AtendimentoConsultaExame> itens = atendimento.getItens();
        List<AtendimentoPagamento> pagamentos = atendimentoPagamentoRepository.findByAtendimentoId(id);

        if (!itens.isEmpty() && pagamentos.isEmpty()) {
            throw new BusinessException(
                    "É necessário informar pelo menos um pagamento para finalizar o atendimento com procedimentos.");
        }

        BigDecimal totalItens = itens.stream()
                .map(i -> i.getPrice() != null ? i.getPrice() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDescontos = pagamentos.stream()
                .map(p -> p.getValorDesconto() != null ? p.getValorDesconto() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalDescontos.compareTo(BigDecimal.ZERO) > 0 && totalItens.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal percentualMax = atendimento.getUsuario().getPercentutalDesconto();
            if (percentualMax == null) percentualMax = BigDecimal.ZERO;

            BigDecimal percentualAplicado = totalDescontos
                    .multiply(new BigDecimal("100"))
                    .divide(totalItens, 2, RoundingMode.HALF_UP);

            if (percentualAplicado.compareTo(percentualMax) > 0) {
                throw new BusinessException(
                        "O desconto aplicado (" + percentualAplicado + "%) excede o limite permitido para o usuário (" + percentualMax + "%).");
            }
        }

        BigDecimal totalPago = pagamentos.stream()
                .map(p -> p.getValor() != null ? p.getValor() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (totalPago.compareTo(totalItens) < 0) {
            String totalPagoFormatted = String.format(new java.util.Locale("pt", "BR"), "%,.2f", totalPago);
            String totalItensFormatted = String.format(new java.util.Locale("pt", "BR"), "%,.2f", totalItens);
            throw new BusinessException(
                    "O valor total pago (R$ " + totalPagoFormatted + ") não pode ser menor que o valor total dos procedimentos (R$ " + totalItensFormatted + ").");
        }

        // Lock clinic row for update to prevent concurrency race conditions on codigoGuia
        Clinic clinic = clinicRepository.findByIdForUpdate(atendimento.getClinica().getId())
                .orElse(atendimento.getClinica());

        if (atendimento.getCodigoGuia() == null) {
            Long codigoGuiaAtual = clinic.getCodigoGuia();
            if (codigoGuiaAtual != null && codigoGuiaAtual != 0L) {
                atendimento.setCodigoGuia(codigoGuiaAtual);
                clinic.setCodigoGuia(codigoGuiaAtual + 1);
                clinicRepository.save(clinic);
            }
        }

        totalsCalculator.recalculateWithPayments(atendimento, pagamentos);
        atendimento.ensureValidationCredentials();
        atendimento.setStatus(AtendimentoStatus.ENCAMINHADO);
        atendimentoRepository.save(atendimento);

        return new AtendimentoResponseDTO(atendimento);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void applyHeader(Atendimento atendimento, AtendimentoRequestDTO data) {
        Client cliente = clientRepository.findById(data.codCliente())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado."));
        Clinic clinica = clinicRepository.findById(data.codClinica())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Clínica não encontrada."));

        atendimento.setDataConsultaExame(data.dataConsultaExame());
        atendimento.setTurno(data.turno());
        atendimento.setObservacao(data.observacao());
        atendimento.setCliente(cliente);
        atendimento.setClinica(clinica);
        atendimento.setParcelas(data.parcelas());
    }

    private void applyItems(Atendimento atendimento, List<AtendimentoConsultaExameRequestDTO> itemDtos) {
        for (AtendimentoConsultaExameRequestDTO dto : itemDtos) {
            Doctor doctor = null;
            if (dto.codMedico() != null && dto.codMedico() != 0) {
                doctor = doctorRepository.findById(dto.codMedico())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                                "Médico não encontrado: id=" + dto.codMedico()));
            }

            MedicalProcedure procedure = medicalProcedureRepository.findById(dto.codMedicalProcedure())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                            "Procedimento/exame não encontrado: id=" + dto.codMedicalProcedure()));

            AtendimentoConsultaExame item = new AtendimentoConsultaExame();
            item.setAtendimento(atendimento);
            item.setDoctor(doctor);
            item.setMedicalProcedure(procedure);
            item.setTransferValue(dto.transferValue());
            item.setPrice(dto.price());
            item.setTransferValueCard(dto.transferValueCard());
            item.setPriceCard(dto.priceCard());

            atendimento.getItens().add(item);
        }
    }

    private void requireAberto(Atendimento atendimento) {
        if (atendimento.getStatus() != AtendimentoStatus.ABERTO) {
            throw new BusinessException(
                    "Este atendimento não pode ser modificado pois seu status é " +
                    atendimento.getStatus().name() + ".");
        }
    }

    private Atendimento findOrThrow(Long id) {
        return atendimentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Atendimento não encontrado."));
    }
}
