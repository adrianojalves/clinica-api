package br.com.ajasoftware.clinica.service.atendimento;

import br.com.ajasoftware.clinica.domain.dto.atendimento.AtendimentoReciboItemDTO;
import br.com.ajasoftware.clinica.domain.entity.atendimento.Atendimento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoConsultaExame;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoPagamento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoStatus;
import br.com.ajasoftware.clinica.domain.entity.company.Company;
import br.com.ajasoftware.clinica.domain.entity.medical.procedures.MedicalProcedure;
import br.com.ajasoftware.clinica.repository.AtendimentoPagamentoRepository;
import br.com.ajasoftware.clinica.repository.AtendimentoRepository;
import br.com.ajasoftware.clinica.service.relatorio.ReportRenderingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import br.com.ajasoftware.clinica.domain.entity.clinics.ClinicDoctorProcedure;
import br.com.ajasoftware.clinica.repository.ClinicDoctorProcedureRepository;
import br.com.ajasoftware.clinica.repository.ReceiptTextRepository;
import br.com.ajasoftware.clinica.domain.entity.receipt.ReceiptText;
import br.com.ajasoftware.clinica.service.qrcode.QrCodeService;
import br.com.ajasoftware.clinica.utils.NumericToWordsPtBr;
import org.springframework.beans.factory.annotation.Value;

@Service
@RequiredArgsConstructor
public class AtendimentoReportService {

    private final AtendimentoRepository atendimentoRepository;
    private final AtendimentoPagamentoRepository pagamentoRepository;
    private final ClinicDoctorProcedureRepository clinicDoctorProcedureRepository;
    private final ReportRenderingService reportRenderingService;
    private final ReceiptTextRepository receiptTextRepository;
    private final QrCodeService qrCodeService;

    @Value("${app.validation.base-url:http://localhost:4200/validar-guia}")
    private String validationBaseUrl;

    @Transactional
    public byte[] generateEncaminhamento(Long id) {
        Atendimento atendimento = findOrThrow(id);
        Company company = reportRenderingService.getCompany();

        if (atendimento.getValidationToken() == null || atendimento.getValidationCode() == null) {
            atendimento.ensureValidationCredentials();
            atendimento = atendimentoRepository.save(atendimento);
        }

        atendimento.getItens().forEach(item -> {
            if (item.getMedicalProcedure() != null) item.getMedicalProcedure().getName();
            if (item.getDoctor() != null) item.getDoctor().getName();
        });
        if (atendimento.getCliente() != null) atendimento.getCliente().getName();
        if (atendimento.getClinica() != null) atendimento.getClinica().getName();

        Long clinicaId = atendimento.getClinica() != null ? atendimento.getClinica().getId() : null;

        Map<Long, String> itemProcedimentoNomes = new HashMap<>();
        for (AtendimentoConsultaExame item : atendimento.getItens()) {
            if (item.getMedicalProcedure() != null) {
                Long doctorId = item.getDoctor() != null ? item.getDoctor().getId() : null;
                Long procedureId = item.getMedicalProcedure().getId();
                String baseName = item.getMedicalProcedure().getName();

                List<ClinicDoctorProcedure> configs =
                        clinicDoctorProcedureRepository.findMatchingConfigurations(clinicaId, doctorId, procedureId);

                String codigoClinica = configs.stream()
                        .map(ClinicDoctorProcedure::getCodigoClinica)
                        .filter(c -> c != null && !c.isBlank())
                        .findFirst()
                        .orElse(null);

                if (codigoClinica != null) {
                    itemProcedimentoNomes.put(item.getId(), codigoClinica.trim() + " - " + baseName);
                } else {
                    itemProcedimentoNomes.put(item.getId(), baseName);
                }
            }
        }

        String validationUrl = buildValidationUrl(atendimento.getValidationToken());
        String qrCodeBase64 = qrCodeService.generateQrCodeBase64(validationUrl, 180, 180);

        Map<String, Object> vars = new HashMap<>();
        vars.put("atendimento", atendimento);
        vars.put("isOrcamento", atendimento.getStatus() == AtendimentoStatus.ABERTO);
        vars.put("observacaoCompleta", buildCombinedObservation(company, atendimento));
        vars.put("itemProcedimentoNomes", itemProcedimentoNomes);
        vars.put("qrCodeBase64", qrCodeBase64);
        vars.put("validationUrl", validationUrl);
        vars.put("validationCode", atendimento.getValidationCode());

        return reportRenderingService.render("atendimento/encaminhamento", vars);
    }

    private String buildValidationUrl(String token) {
        String baseUrl = validationBaseUrl != null ? validationBaseUrl.trim() : "http://localhost:4200/validar-guia";
        char separator = baseUrl.contains("?") ? '&' : '?';
        return baseUrl + separator + "token=" + token;
    }

    @Transactional(readOnly = true)
    public byte[] generateRecibo(Long id) {
        Atendimento atendimento = findOrThrow(id);
        List<AtendimentoPagamento> pagamentos = pagamentoRepository.findByAtendimentoId(id);

        BigDecimal totalBruto = pagamentos.stream()
                .map(p -> p.getValor() != null ? p.getValor() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalDesconto = pagamentos.stream()
                .map(p -> p.getValorDesconto() != null ? p.getValorDesconto() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalEfetivo = totalBruto.subtract(totalDesconto);

        List<AtendimentoReciboItemDTO> itensRecibo = buildReceiptItems(atendimento, pagamentos, totalBruto);

        Company company = reportRenderingService.getCompany();
        String rawReceiptText = receiptTextRepository.findById(0L)
                .map(ReceiptText::getText)
                .orElse("");

        String formattedTotal = "R$ " + String.format(new java.util.Locale("pt", "BR"), "%,.2f", totalEfetivo);
        String formattedDate = atendimento.getDataEmissao() != null
                ? atendimento.getDataEmissao().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                : "";
        String clientName = (atendimento.getCliente() != null) ? atendimento.getCliente().getName() : "";
        String companyName = "";
        if (company != null) {
            companyName = company.getTradeName() != null ? company.getTradeName() : company.getCorporateName();
            if (companyName == null) companyName = "";
        }

        String extensoValue = NumericToWordsPtBr.convertToWords(totalEfetivo);

        String replacedText = rawReceiptText;
        if (replacedText != null) {
            replacedText = replacedText.replace("{valor_total}", formattedTotal)
                                       .replace("[valor_total]", formattedTotal)
                                       .replace("{data}", formattedDate)
                                       .replace("[data]", formattedDate)
                                       .replace("{nome_cliente}", clientName)
                                       .replace("[nome_cliente]", clientName)
                                       .replace("{nome_empresa}", companyName)
                                       .replace("[nome_empresa]", companyName)
                                       .replace("{nome_extenso}", extensoValue)
                                       .replace("[nome_extenso]", extensoValue);
        } else {
            replacedText = "";
        }

        if (atendimento.getCliente() != null) {
            atendimento.getCliente().getName();
            atendimento.getCliente().getCpf();
        }

        Map<String, Object> vars = new HashMap<>();
        vars.put("atendimento", atendimento);
        vars.put("pagamentos", pagamentos);
        vars.put("itensRecibo", itensRecibo);
        vars.put("totalItens", itensRecibo.stream()
                .map(AtendimentoReciboItemDTO::adjustedPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        vars.put("totalBruto", totalBruto);
        vars.put("totalDesconto", totalDesconto);
        vars.put("totalEfetivo", totalEfetivo);
        vars.put("textoRecibo", replacedText);
        vars.put("company", company);
        vars.put("isOrcamento", atendimento.getStatus() == AtendimentoStatus.ABERTO);

        return reportRenderingService.render("atendimento/recibo", vars);
    }

    /**
     * Builds the list of procedures shown on the receipt. Each item price is resolved
     * (card price when any card payment exists) and then proportionally adjusted so that
     * the sum of the items always matches the gross total of the payments.
     */
    private List<AtendimentoReciboItemDTO> buildReceiptItems(Atendimento atendimento,
                                                             List<AtendimentoPagamento> pagamentos,
                                                             BigDecimal totalBruto) {
        List<AtendimentoConsultaExame> itens = atendimento.getItens() != null ? atendimento.getItens() : List.of();
        if (itens.isEmpty()) return List.of();

        boolean hasCardPayment = pagamentos.stream()
                .anyMatch(p -> p.getTipoPagamento() != null && p.getTipoPagamento().isCartao());

        List<BigDecimal> originalPrices = itens.stream()
                .map(item -> {
                    BigDecimal p = resolveItemPrice(item, hasCardPayment);
                    return p != null ? p : BigDecimal.ZERO;
                })
                .toList();
        BigDecimal originalTotal = originalPrices.stream().reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal target = pagamentos.isEmpty() ? originalTotal : totalBruto;
        List<BigDecimal> adjustedPrices = calculateProportional(originalPrices, originalTotal, target);

        List<AtendimentoReciboItemDTO> result = new ArrayList<>();
        for (int i = 0; i < itens.size(); i++) {
            MedicalProcedure mp = itens.get(i).getMedicalProcedure();
            String name = mp != null ? mp.getName() : "—";
            BigDecimal original = originalPrices.get(i);
            BigDecimal adjusted = adjustedPrices.get(i);
            result.add(new AtendimentoReciboItemDTO(name, original, original.subtract(adjusted), adjusted));
        }
        return result;
    }

    private List<BigDecimal> calculateProportional(List<BigDecimal> originalPrices, BigDecimal originalTotal, BigDecimal targetTotal) {
        if (originalPrices.isEmpty()) return List.of();

        List<BigDecimal> result = new ArrayList<>();
        BigDecimal assigned = BigDecimal.ZERO;

        if (originalTotal.compareTo(BigDecimal.ZERO) == 0) {
            BigDecimal each = originalPrices.size() == 1
                    ? targetTotal
                    : targetTotal.divide(new BigDecimal(originalPrices.size()), 2, RoundingMode.DOWN);
            for (int i = 0; i < originalPrices.size() - 1; i++) {
                result.add(each);
                assigned = assigned.add(each);
            }
            result.add(targetTotal.subtract(assigned));
            return result;
        }

        for (int i = 0; i < originalPrices.size() - 1; i++) {
            BigDecimal adjusted = originalPrices.get(i)
                    .multiply(targetTotal)
                    .divide(originalTotal, 2, RoundingMode.DOWN);
            result.add(adjusted);
            assigned = assigned.add(adjusted);
        }
        result.add(targetTotal.subtract(assigned));

        return result;
    }

    private BigDecimal resolveItemPrice(AtendimentoConsultaExame item, boolean hasCardPayment) {
        if (hasCardPayment) {
            BigDecimal card = item.getPriceCard();
            if (card != null && card.compareTo(BigDecimal.ZERO) != 0) return card;
        }
        return item.getPrice();
    }

    private String buildCombinedObservation(Company company, Atendimento atendimento) {
        String companyObs = (company != null && company.getObservacao() != null && !company.getObservacao().isBlank())
                ? company.getObservacao().trim() : null;
        String atendimentoObs = (atendimento.getObservacao() != null && !atendimento.getObservacao().isBlank())
                ? atendimento.getObservacao().trim() : null;

        if (companyObs != null && atendimentoObs != null) return companyObs + "\n\n" + atendimentoObs;
        if (companyObs != null) return companyObs;
        return atendimentoObs;
    }

    private Atendimento findOrThrow(Long id) {
        return atendimentoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Atendimento não encontrado."));
    }
}
