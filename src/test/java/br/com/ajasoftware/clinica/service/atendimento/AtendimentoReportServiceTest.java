package br.com.ajasoftware.clinica.service.atendimento;

import br.com.ajasoftware.clinica.domain.entity.atendimento.Atendimento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoPagamento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoStatus;
import br.com.ajasoftware.clinica.domain.entity.atendimento.TipoPagamento;
import br.com.ajasoftware.clinica.domain.entity.client.Client;
import br.com.ajasoftware.clinica.domain.entity.company.Company;
import br.com.ajasoftware.clinica.domain.entity.receipt.ReceiptText;
import br.com.ajasoftware.clinica.domain.entity.clinics.Clinic;
import br.com.ajasoftware.clinica.repository.AtendimentoPagamentoRepository;
import br.com.ajasoftware.clinica.repository.AtendimentoRepository;
import br.com.ajasoftware.clinica.repository.ClinicDoctorProcedureRepository;
import br.com.ajasoftware.clinica.repository.ReceiptTextRepository;
import br.com.ajasoftware.clinica.service.qrcode.QrCodeService;
import br.com.ajasoftware.clinica.service.relatorio.ReportRenderingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AtendimentoReportServiceTest {

    @Mock
    private AtendimentoRepository atendimentoRepository;

    @Mock
    private AtendimentoPagamentoRepository pagamentoRepository;

    @Mock
    private ClinicDoctorProcedureRepository clinicDoctorProcedureRepository;

    @Mock
    private ReportRenderingService reportRenderingService;

    @Mock
    private ReceiptTextRepository receiptTextRepository;

    @Mock
    private QrCodeService qrCodeService;

    @InjectMocks
    private AtendimentoReportService atendimentoReportService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("Should successfully replace receipt tags and render PDF")
    void shouldSuccessfullyReplaceReceiptTagsAndRenderPdf() {
        // Arrange
        Long id = 1L;

        Client client = new Client();
        client.setName("John Doe");

        Atendimento atendimento = new Atendimento();
        atendimento.setId(id);
        atendimento.setCliente(client);
        atendimento.setStatus(AtendimentoStatus.ENCAMINHADO);
        atendimento.setDataEmissao(LocalDateTime.of(2026, 7, 29, 14, 0));

        AtendimentoPagamento pagamento = new AtendimentoPagamento();
        pagamento.setTipoPagamento(TipoPagamento.DINHEIRO);
        pagamento.setValor(new BigDecimal("150.00"));
        pagamento.setValorDesconto(new BigDecimal("10.00"));

        Company company = new Company();
        company.setTradeName("My Clinic");

        ReceiptText receiptText = new ReceiptText(0L, "Receipt of {valor_total} ({nome_extenso}) on {data} for {nome_cliente} at {nome_empresa}");

        when(atendimentoRepository.findById(id)).thenReturn(Optional.of(atendimento));
        when(pagamentoRepository.findByAtendimentoId(id)).thenReturn(List.of(pagamento));
        when(reportRenderingService.getCompany()).thenReturn(company);
        when(receiptTextRepository.findById(0L)).thenReturn(Optional.of(receiptText));
        
        byte[] expectedPdf = new byte[]{1, 2, 3};
        when(reportRenderingService.render(eq("atendimento/recibo"), any())).thenReturn(expectedPdf);

        // Act
        byte[] result = atendimentoReportService.generateRecibo(id);

        // Assert
        assertNotNull(result);
        assertArrayEquals(expectedPdf, result);

        ArgumentCaptor<Map<String, Object>> mapCaptor = ArgumentCaptor.forClass(Map.class);
        verify(reportRenderingService).render(eq("atendimento/recibo"), mapCaptor.capture());

        Map<String, Object> vars = mapCaptor.getValue();
        assertEquals(atendimento, vars.get("atendimento"));
        assertEquals(company, vars.get("company"));
        assertEquals(new BigDecimal("150.00"), vars.get("totalBruto"));
        assertEquals(new BigDecimal("10.00"), vars.get("totalDesconto"));
        assertEquals(new BigDecimal("140.00"), vars.get("totalEfetivo"));
        
        String expectedReplacedText = "Receipt of R$ 140,00 (Cento e quarenta reais) on 29/07/2026 for John Doe at My Clinic";
        assertEquals(expectedReplacedText, vars.get("textoRecibo"));
    }

    @Test
    @DisplayName("Should successfully generate encaminhamento report with QR code and validation variables")
    void shouldSuccessfullyGenerateEncaminhamentoWithQrCode() {
        // Arrange
        Long id = 1L;

        Client client = new Client();
        client.setName("Jane Doe");

        Clinic clinic = new Clinic();
        clinic.setId(10L);
        clinic.setName("Clinica Teste");

        Atendimento atendimento = new Atendimento();
        atendimento.setId(id);
        atendimento.setCliente(client);
        atendimento.setClinica(clinic);
        atendimento.setStatus(AtendimentoStatus.ENCAMINHADO);
        atendimento.setValidationToken("test-token-uuid-1234");
        atendimento.setValidationCode("VAL-1234-ABCD");

        Company company = new Company();
        company.setTradeName("PrismaMed");

        when(atendimentoRepository.findById(id)).thenReturn(Optional.of(atendimento));
        when(reportRenderingService.getCompany()).thenReturn(company);
        when(qrCodeService.generateQrCodeBase64(any(), eq(180), eq(180)))
                .thenReturn("data:image/png;base64,mockQrCode");

        byte[] expectedPdf = new byte[]{1, 2, 3, 4};
        when(reportRenderingService.render(eq("atendimento/encaminhamento"), any())).thenReturn(expectedPdf);

        // Act
        byte[] result = atendimentoReportService.generateEncaminhamento(id);

        // Assert
        assertNotNull(result);
        assertArrayEquals(expectedPdf, result);

        ArgumentCaptor<Map<String, Object>> mapCaptor = ArgumentCaptor.forClass(Map.class);
        verify(reportRenderingService).render(eq("atendimento/encaminhamento"), mapCaptor.capture());

        Map<String, Object> vars = mapCaptor.getValue();
        assertEquals(atendimento, vars.get("atendimento"));
        assertEquals("data:image/png;base64,mockQrCode", vars.get("qrCodeBase64"));
        assertEquals("VAL-1234-ABCD", vars.get("validationCode"));
        assertTrue(vars.containsKey("validationUrl"));
        assertTrue(vars.get("validationUrl").toString().contains("test-token-uuid-1234"));
    }
}
