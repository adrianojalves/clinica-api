package br.com.ajasoftware.clinica.service.atendimento;

import br.com.ajasoftware.clinica.domain.entity.User;
import br.com.ajasoftware.clinica.domain.entity.atendimento.Atendimento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoConsultaExame;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoPagamento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoStatus;
import br.com.ajasoftware.clinica.domain.entity.client.Client;
import br.com.ajasoftware.clinica.domain.entity.clinics.Clinic;
import br.com.ajasoftware.clinica.exceptions.BusinessException;
import br.com.ajasoftware.clinica.repository.AtendimentoPagamentoRepository;
import br.com.ajasoftware.clinica.repository.AtendimentoRepository;
import br.com.ajasoftware.clinica.repository.ClinicRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AtendimentoServiceFinalizarTest {

    @Mock private AtendimentoRepository atendimentoRepository;
    @Mock private ClinicRepository clinicRepository;
    @Mock private AtendimentoPagamentoRepository atendimentoPagamentoRepository;
    @Mock private AtendimentoTotalsCalculator totalsCalculator;

    @InjectMocks
    private AtendimentoService atendimentoService;

    private Atendimento mockAtendimento;
    private Clinic mockClinic;
    private User mockUser;
    private Client mockClient;

    @BeforeEach
    void setUp() {
        mockUser = new User();
        mockUser.setId(1L);
        mockUser.setPercentutalDesconto(new BigDecimal("10.00")); // 10% limit

        mockClinic = new Clinic();
        mockClinic.setId(2L);
        mockClinic.setCodigoGuia(100L);

        mockClient = new Client();
        mockClient.setId(10L);
        mockClient.setName("João da Silva");

        mockAtendimento = new Atendimento();
        mockAtendimento.setId(123L);
        mockAtendimento.setStatus(AtendimentoStatus.ABERTO);
        mockAtendimento.setClinica(mockClinic);
        mockAtendimento.setUsuario(mockUser);
        mockAtendimento.setCliente(mockClient);
    }

    @Test
    @DisplayName("Should successfully finalize appointment when total paid is equal to or greater than items price")
    void finalizeSuccessfully() {
        // Arrange
        AtendimentoConsultaExame item = new AtendimentoConsultaExame();
        item.setPrice(new BigDecimal("150.00"));
        mockAtendimento.setItens(List.of(item));

        AtendimentoPagamento pagamento = new AtendimentoPagamento();
        pagamento.setValor(new BigDecimal("150.00"));
        pagamento.setValorDesconto(BigDecimal.ZERO);
        List<AtendimentoPagamento> pagamentos = List.of(pagamento);

        when(atendimentoRepository.findById(123L)).thenReturn(Optional.of(mockAtendimento));
        when(atendimentoPagamentoRepository.findByAtendimentoId(123L)).thenReturn(pagamentos);
        when(clinicRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(mockClinic));

        // Act
        assertDoesNotThrow(() -> atendimentoService.finalizar(123L));

        // Assert
        assertEquals(AtendimentoStatus.ENCAMINHADO, mockAtendimento.getStatus());
        verify(totalsCalculator).recalculateWithPayments(mockAtendimento, pagamentos);
        verify(atendimentoRepository).save(mockAtendimento);
    }

    @Test
    @DisplayName("Should throw BusinessException when total paid is less than items price")
    void throwExceptionWhenPaidIsLess() {
        // Arrange
        AtendimentoConsultaExame item = new AtendimentoConsultaExame();
        item.setPrice(new BigDecimal("150.00"));
        mockAtendimento.setItens(List.of(item));

        // Total paid: 130.00 (140.00 - 10.00 discount), which is less than 150.00 total items
        AtendimentoPagamento pagamento = new AtendimentoPagamento();
        pagamento.setValor(new BigDecimal("140.00"));
        pagamento.setValorDesconto(new BigDecimal("10.00"));
        List<AtendimentoPagamento> pagamentos = List.of(pagamento);

        when(atendimentoRepository.findById(123L)).thenReturn(Optional.of(mockAtendimento));
        when(atendimentoPagamentoRepository.findByAtendimentoId(123L)).thenReturn(pagamentos);

        // Act & Assert
        BusinessException exception = assertThrows(BusinessException.class, 
                () -> atendimentoService.finalizar(123L));
        
        assertTrue(exception.getMessage().contains("O valor total pago (R$ 140,00) não pode ser menor que o valor total dos procedimentos (R$ 150,00)"));
        verify(atendimentoRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should successfully finalize appointment when gross payment is equal to items price even with discount")
    void finalizeSuccessfullyWithDiscount() {
        // Arrange
        AtendimentoConsultaExame item = new AtendimentoConsultaExame();
        item.setPrice(new BigDecimal("150.00"));
        mockAtendimento.setItens(List.of(item));

        AtendimentoPagamento pagamento = new AtendimentoPagamento();
        pagamento.setValor(new BigDecimal("150.00"));
        pagamento.setValorDesconto(new BigDecimal("10.00")); // net paid is 140.00 but gross is 150.00
        List<AtendimentoPagamento> pagamentos = List.of(pagamento);

        when(atendimentoRepository.findById(123L)).thenReturn(Optional.of(mockAtendimento));
        when(atendimentoPagamentoRepository.findByAtendimentoId(123L)).thenReturn(pagamentos);
        when(clinicRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(mockClinic));

        // Act
        assertDoesNotThrow(() -> atendimentoService.finalizar(123L));

        // Assert
        assertEquals(AtendimentoStatus.ENCAMINHADO, mockAtendimento.getStatus());
        verify(totalsCalculator).recalculateWithPayments(mockAtendimento, pagamentos);
        verify(atendimentoRepository).save(mockAtendimento);
    }
}
