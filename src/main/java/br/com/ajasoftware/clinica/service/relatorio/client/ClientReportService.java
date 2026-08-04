package br.com.ajasoftware.clinica.service.relatorio.client;

import br.com.ajasoftware.clinica.domain.dto.relatorio.client.ClientReportFilter;
import br.com.ajasoftware.clinica.domain.dto.relatorio.client.ClientReportItemDTO;
import br.com.ajasoftware.clinica.domain.entity.client.Client;
import br.com.ajasoftware.clinica.domain.filter.client.ClientFilter;
import br.com.ajasoftware.clinica.repository.ClientRepository;
import br.com.ajasoftware.clinica.repository.AtendimentoRepository;
import br.com.ajasoftware.clinica.service.relatorio.ReportRenderingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ClientReportService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final ClientRepository clientRepository;
    private final AtendimentoRepository atendimentoRepository;
    private final ReportRenderingService reportRenderingService;

    @Transactional(readOnly = true)
    public byte[] generate(ClientReportFilter filter) {
        ClientFilter clientFilter = new ClientFilter();
        clientFilter.setBirthDateStart(filter.getBirthDateStart());
        clientFilter.setBirthDateEnd(filter.getBirthDateEnd());

        List<Client> clients = clientRepository.findListWithFilter(clientFilter);

        List<ClientReportItemDTO> items = clients.stream().map(c -> {
            LocalDateTime firstApp = atendimentoRepository.findFirstAppointmentDateByClientId(c.getId());
            LocalDateTime lastApp = atendimentoRepository.findLastAppointmentDateByClientId(c.getId());
            return new ClientReportItemDTO(
                    c.getId(),
                    c.getName(),
                    c.getBirthDate(),
                    firstApp,
                    lastApp
            );
        }).toList();

        Map<String, Object> vars = new HashMap<>();
        vars.put("itens", items);
        vars.put("filtrosAplicados", buildFilterSummary(filter));
        vars.put("totalItens", items.size());

        return reportRenderingService.render("financeiro/cliente/relatorio-cliente", vars);
    }

    private Map<String, String> buildFilterSummary(ClientReportFilter filter) {
        Map<String, String> summary = new LinkedHashMap<>();

        if (filter.getBirthDateStart() != null && filter.getBirthDateEnd() != null) {
            summary.put("Período de Nascimento",
                    filter.getBirthDateStart().format(DATE_FMT) + " a " + filter.getBirthDateEnd().format(DATE_FMT));
        } else if (filter.getBirthDateStart() != null) {
            summary.put("Nascidos a partir de", filter.getBirthDateStart().format(DATE_FMT));
        } else if (filter.getBirthDateEnd() != null) {
            summary.put("Nascidos até", filter.getBirthDateEnd().format(DATE_FMT));
        } else {
            summary.put("Nascimento", "Todos");
        }

        return summary;
    }
}
