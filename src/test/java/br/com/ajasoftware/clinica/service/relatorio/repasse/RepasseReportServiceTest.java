package br.com.ajasoftware.clinica.service.relatorio.repasse;

import br.com.ajasoftware.clinica.domain.dto.relatorio.repasse.RepasseClinicaGroupDTO;
import br.com.ajasoftware.clinica.domain.dto.relatorio.repasse.RepasseReportFilter;
import br.com.ajasoftware.clinica.domain.dto.relatorio.repasse.RepasseReportType;
import br.com.ajasoftware.clinica.domain.entity.atendimento.Atendimento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoConsultaExame;
import br.com.ajasoftware.clinica.domain.entity.client.Client;
import br.com.ajasoftware.clinica.domain.entity.clinics.Clinic;
import br.com.ajasoftware.clinica.domain.entity.clinics.PeriodPayment;
import br.com.ajasoftware.clinica.domain.entity.doctors.Doctor;
import br.com.ajasoftware.clinica.domain.entity.medical.procedures.MedicalProcedure;
import br.com.ajasoftware.clinica.repository.AtendimentoRepository;
import br.com.ajasoftware.clinica.repository.ClinicRepository;
import br.com.ajasoftware.clinica.service.relatorio.ReportRenderingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RepasseReportServiceTest {

    @Mock
    private AtendimentoRepository atendimentoRepository;

    @Mock
    private ClinicRepository clinicRepository;

    @Mock
    private ReportRenderingService reportRenderingService;

    @InjectMocks
    private RepasseReportService repasseReportService;

    @Captor
    private ArgumentCaptor<Map<String, Object>> variablesCaptor;

    private List<Atendimento> mockAtendimentos;

    @BeforeEach
    void setUp() {
        LocalDateTime day1 = LocalDateTime.of(2026, 7, 13, 10, 0); // Monday
        LocalDateTime day2 = LocalDateTime.of(2026, 7, 14, 15, 30); // Tuesday
        LocalDateTime day15 = LocalDateTime.of(2026, 7, 15, 9, 0); // Fortnight 1 end
        LocalDateTime day16 = LocalDateTime.of(2026, 7, 16, 14, 0); // Fortnight 2 start

        Clinic clinicAlpha = new Clinic();
        clinicAlpha.setId(10L);
        clinicAlpha.setName("Clinic Alpha");
        clinicAlpha.setPeriodPayment(PeriodPayment.DIARIO);

        Client clientA = new Client();
        clientA.setName("Client A");

        Client clientB = new Client();
        clientB.setName("Client B");

        Client clientC = new Client();
        clientC.setName("Client C");

        Client clientD = new Client();
        clientD.setName("Client D");

        Atendimento a1 = new Atendimento();
        a1.setId(1L);
        a1.setCliente(clientA);
        a1.setClinica(clinicAlpha);
        a1.setDataEmissao(day1);
        a1.setTotalPrice(new BigDecimal("100.00"));
        a1.setValorAcrescimo(BigDecimal.ZERO);
        a1.setValorDesconto(BigDecimal.ZERO);
        a1.setTotalTransferValue(new BigDecimal("80.00"));
        a1.setTotalTransferValueCard(BigDecimal.ZERO);
        a1.setItens(new ArrayList<>());

        Atendimento a2 = new Atendimento();
        a2.setId(2L);
        a2.setCliente(clientB);
        a2.setClinica(clinicAlpha);
        a2.setDataEmissao(day2);
        a2.setTotalPrice(new BigDecimal("200.00"));
        a2.setValorAcrescimo(BigDecimal.ZERO);
        a2.setValorDesconto(BigDecimal.ZERO);
        a2.setTotalTransferValue(new BigDecimal("160.00"));
        a2.setTotalTransferValueCard(BigDecimal.ZERO);
        a2.setItens(new ArrayList<>());

        Atendimento a3 = new Atendimento();
        a3.setId(3L);
        a3.setCliente(clientC);
        a3.setClinica(clinicAlpha);
        a3.setDataEmissao(day15);
        a3.setTotalPrice(new BigDecimal("150.00"));
        a3.setValorAcrescimo(BigDecimal.ZERO);
        a3.setValorDesconto(BigDecimal.ZERO);
        a3.setTotalTransferValue(new BigDecimal("120.00"));
        a3.setTotalTransferValueCard(BigDecimal.ZERO);
        a3.setItens(new ArrayList<>());

        Atendimento a4 = new Atendimento();
        a4.setId(4L);
        a4.setCliente(clientD);
        a4.setClinica(clinicAlpha);
        a4.setDataEmissao(day16);
        a4.setTotalPrice(new BigDecimal("300.00"));
        a4.setValorAcrescimo(BigDecimal.ZERO);
        a4.setValorDesconto(BigDecimal.ZERO);
        a4.setTotalTransferValue(new BigDecimal("240.00"));
        a4.setTotalTransferValueCard(BigDecimal.ZERO);
        a4.setItens(new ArrayList<>());

        mockAtendimentos = List.of(a1, a2, a3, a4);
    }

    @Test
    @DisplayName("Should generate synthetic report without sub-grouping")
    void generateSyntheticReport() {
        // Arrange
        RepasseReportFilter filter = new RepasseReportFilter();
        filter.setTipoRelatorio(RepasseReportType.SINTETICO);

        when(atendimentoRepository.findEntitiesForRepasseReport(any(), any(), any())).thenReturn(mockAtendimentos);
        when(reportRenderingService.render(eq("financeiro/repasse/relatorio-repasse"), variablesCaptor.capture())).thenReturn(new byte[]{1, 2, 3});

        // Act
        byte[] pdf = repasseReportService.generate(filter);

        // Assert
        assertNotNull(pdf);
        assertEquals(3, pdf.length);

        Map<String, Object> vars = variablesCaptor.getValue();
        List<RepasseClinicaGroupDTO> grupos = (List<RepasseClinicaGroupDTO>) vars.get("grupos");
        assertEquals(1, grupos.size());
        assertFalse((Boolean) vars.get("isAnalitico"));

        RepasseClinicaGroupDTO group = grupos.get(0);
        assertEquals("Clinic Alpha", group.clinicaName());
        assertEquals(1, group.periodGroups().size());
        assertNull(group.periodGroups().get(0).periodLabel());
        assertEquals(4, group.periodGroups().get(0).itens().size());
    }

    @Test
    @DisplayName("Should group items by day when ANALITICO and DIARIO")
    void generateAnaliticoDiario() {
        // Arrange
        RepasseReportFilter filter = new RepasseReportFilter();
        filter.setTipoRelatorio(RepasseReportType.ANALITICO);

        when(atendimentoRepository.findEntitiesForRepasseReport(any(), any(), any())).thenReturn(mockAtendimentos);
        when(reportRenderingService.render(eq("financeiro/repasse/relatorio-repasse"), variablesCaptor.capture())).thenReturn(new byte[]{4, 5});

        // Act
        repasseReportService.generate(filter);

        // Assert
        Map<String, Object> vars = variablesCaptor.getValue();
        List<RepasseClinicaGroupDTO> grupos = (List<RepasseClinicaGroupDTO>) vars.get("grupos");
        assertTrue((Boolean) vars.get("isAnalitico"));
        RepasseClinicaGroupDTO group = grupos.get(0);
        
        // Items are DIARIO, should have 4 separate period groups (one for each day)
        assertEquals(4, group.periodGroups().size());
        assertEquals("Dia 13/07/2026", group.periodGroups().get(0).periodLabel());
        assertEquals("Dia 14/07/2026", group.periodGroups().get(1).periodLabel());
        assertEquals("Dia 15/07/2026", group.periodGroups().get(2).periodLabel());
        assertEquals("Dia 16/07/2026", group.periodGroups().get(3).periodLabel());
    }

    @Test
    @DisplayName("Should group items by week when ANALITICO and SEMANAL")
    void generateAnaliticoSemanal() {
        // Arrange
        RepasseReportFilter filter = new RepasseReportFilter();
        filter.setTipoRelatorio(RepasseReportType.ANALITICO);

        Clinic clinicBeta = new Clinic();
        clinicBeta.setName("Clinic Beta");
        clinicBeta.setPeriodPayment(PeriodPayment.SEMANAL);

        Client clientA = new Client();
        clientA.setName("A");

        Atendimento a1 = new Atendimento();
        a1.setId(1L);
        a1.setCliente(clientA);
        a1.setClinica(clinicBeta);
        a1.setDataEmissao(LocalDateTime.of(2026, 7, 13, 10, 0));
        a1.setTotalPrice(BigDecimal.ONE);
        a1.setValorAcrescimo(BigDecimal.ZERO);
        a1.setValorDesconto(BigDecimal.ZERO);
        a1.setTotalTransferValue(BigDecimal.ONE);
        a1.setTotalTransferValueCard(BigDecimal.ZERO);

        Atendimento a2 = new Atendimento();
        a2.setId(2L);
        a2.setCliente(clientA);
        a2.setClinica(clinicBeta);
        a2.setDataEmissao(LocalDateTime.of(2026, 7, 19, 15, 30));
        a2.setTotalPrice(BigDecimal.ONE);
        a2.setValorAcrescimo(BigDecimal.ZERO);
        a2.setValorDesconto(BigDecimal.ZERO);
        a2.setTotalTransferValue(BigDecimal.ONE);
        a2.setTotalTransferValueCard(BigDecimal.ZERO);

        Atendimento a3 = new Atendimento();
        a3.setId(3L);
        a3.setCliente(clientA);
        a3.setClinica(clinicBeta);
        a3.setDataEmissao(LocalDateTime.of(2026, 7, 20, 9, 0));
        a3.setTotalPrice(BigDecimal.ONE);
        a3.setValorAcrescimo(BigDecimal.ZERO);
        a3.setValorDesconto(BigDecimal.ZERO);
        a3.setTotalTransferValue(BigDecimal.ONE);
        a3.setTotalTransferValueCard(BigDecimal.ZERO);

        when(atendimentoRepository.findEntitiesForRepasseReport(any(), any(), any())).thenReturn(List.of(a1, a2, a3));
        when(reportRenderingService.render(eq("financeiro/repasse/relatorio-repasse"), variablesCaptor.capture())).thenReturn(new byte[]{});

        // Act
        repasseReportService.generate(filter);

        // Assert
        Map<String, Object> vars = variablesCaptor.getValue();
        List<RepasseClinicaGroupDTO> grupos = (List<RepasseClinicaGroupDTO>) vars.get("grupos");
        RepasseClinicaGroupDTO group = grupos.get(0);

        assertEquals(2, group.periodGroups().size());
        assertEquals("Semana de 13/07/2026 a 19/07/2026", group.periodGroups().get(0).periodLabel());
        assertEquals("Semana de 20/07/2026 a 26/07/2026", group.periodGroups().get(1).periodLabel());
        assertEquals(2, group.periodGroups().get(0).itens().size());
        assertEquals(1, group.periodGroups().get(1).itens().size());
    }

    @Test
    @DisplayName("Should group items by fortnight when ANALITICO and QUINZENAL")
    void generateAnaliticoQuinzenal() {
        // Arrange
        RepasseReportFilter filter = new RepasseReportFilter();
        filter.setTipoRelatorio(RepasseReportType.ANALITICO);

        Clinic clinicBeta = new Clinic();
        clinicBeta.setName("Clinic Beta");
        clinicBeta.setPeriodPayment(PeriodPayment.QUINZENAL);

        Client clientA = new Client();
        clientA.setName("A");

        Atendimento a1 = new Atendimento();
        a1.setId(1L);
        a1.setCliente(clientA);
        a1.setClinica(clinicBeta);
        a1.setDataEmissao(LocalDateTime.of(2026, 7, 5, 10, 0));
        a1.setTotalPrice(BigDecimal.ONE);
        a1.setValorAcrescimo(BigDecimal.ZERO);
        a1.setValorDesconto(BigDecimal.ZERO);
        a1.setTotalTransferValue(BigDecimal.ONE);
        a1.setTotalTransferValueCard(BigDecimal.ZERO);

        Atendimento a2 = new Atendimento();
        a2.setId(2L);
        a2.setCliente(clientA);
        a2.setClinica(clinicBeta);
        a2.setDataEmissao(LocalDateTime.of(2026, 7, 15, 15, 30));
        a2.setTotalPrice(BigDecimal.ONE);
        a2.setValorAcrescimo(BigDecimal.ZERO);
        a2.setValorDesconto(BigDecimal.ZERO);
        a2.setTotalTransferValue(BigDecimal.ONE);
        a2.setTotalTransferValueCard(BigDecimal.ZERO);

        Atendimento a3 = new Atendimento();
        a3.setId(3L);
        a3.setCliente(clientA);
        a3.setClinica(clinicBeta);
        a3.setDataEmissao(LocalDateTime.of(2026, 7, 16, 9, 0));
        a3.setTotalPrice(BigDecimal.ONE);
        a3.setValorAcrescimo(BigDecimal.ZERO);
        a3.setValorDesconto(BigDecimal.ZERO);
        a3.setTotalTransferValue(BigDecimal.ONE);
        a3.setTotalTransferValueCard(BigDecimal.ZERO);

        when(atendimentoRepository.findEntitiesForRepasseReport(any(), any(), any())).thenReturn(List.of(a1, a2, a3));
        when(reportRenderingService.render(eq("financeiro/repasse/relatorio-repasse"), variablesCaptor.capture())).thenReturn(new byte[]{});

        // Act
        repasseReportService.generate(filter);

        // Assert
        Map<String, Object> vars = variablesCaptor.getValue();
        List<RepasseClinicaGroupDTO> grupos = (List<RepasseClinicaGroupDTO>) vars.get("grupos");
        RepasseClinicaGroupDTO group = grupos.get(0);

        assertEquals(2, group.periodGroups().size());
        assertEquals("Quinzena de 01/07/2026 a 15/07/2026", group.periodGroups().get(0).periodLabel());
        assertEquals("Quinzena de 16/07/2026 a 31/07/2026", group.periodGroups().get(1).periodLabel());
    }

    @Test
    @DisplayName("Should use somente-repasse template when somenteRepasse is true and include procedure items when ANALITICO")
    void generateSomenteRepasseReportAnalitico() {
        // Arrange
        RepasseReportFilter filter = new RepasseReportFilter();
        filter.setSomenteRepasse(true);
        filter.setTipoRelatorio(RepasseReportType.ANALITICO);

        MedicalProcedure proc1 = new MedicalProcedure();
        proc1.setName("Hemograma");

        Doctor doc1 = new Doctor();
        doc1.setName("Dr. John");

        AtendimentoConsultaExame item1 = new AtendimentoConsultaExame();
        item1.setMedicalProcedure(proc1);
        item1.setDoctor(doc1);
        item1.setPrice(new BigDecimal("100.00"));
        item1.setTransferValue(new BigDecimal("80.00"));

        mockAtendimentos.get(0).setItens(List.of(item1));

        when(atendimentoRepository.findEntitiesForRepasseReport(any(), any(), any())).thenReturn(mockAtendimentos);
        when(reportRenderingService.render(eq("financeiro/repasse/relatorio-repasse-somente-repasse"), variablesCaptor.capture())).thenReturn(new byte[]{7, 8, 9});

        // Act
        byte[] pdf = repasseReportService.generate(filter);

        // Assert
        assertNotNull(pdf);
        assertEquals(3, pdf.length);

        Map<String, Object> vars = variablesCaptor.getValue();
        assertTrue((Boolean) vars.get("isAnalitico"));
        Map<String, String> filtros = (Map<String, String>) vars.get("filtrosAplicados");
        assertEquals("Sim", filtros.get("Somente Repasse"));
        assertEquals("Analítico", filtros.get("Tipo"));

        List<RepasseClinicaGroupDTO> grupos = (List<RepasseClinicaGroupDTO>) vars.get("grupos");
        assertEquals(1, grupos.get(0).periodGroups().get(0).itens().get(0).procedimentos().size());
        assertEquals("Hemograma", grupos.get(0).periodGroups().get(0).itens().get(0).procedimentos().get(0).procedureName());
        assertEquals(new BigDecimal("80.00"), grupos.get(0).periodGroups().get(0).itens().get(0).procedimentos().get(0).totalProcedureTransfer());
    }
}
