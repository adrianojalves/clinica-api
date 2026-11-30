package br.com.ajasoftware.clinica.service.atendimento;

import br.com.ajasoftware.clinica.domain.dto.atendimento.AtendimentoValidationResponseDTO;
import br.com.ajasoftware.clinica.domain.entity.atendimento.Atendimento;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoConsultaExame;
import br.com.ajasoftware.clinica.domain.entity.atendimento.AtendimentoStatus;
import br.com.ajasoftware.clinica.domain.entity.client.Client;
import br.com.ajasoftware.clinica.domain.entity.clinics.Clinic;
import br.com.ajasoftware.clinica.domain.entity.medical.procedures.MedicalProcedure;
import br.com.ajasoftware.clinica.repository.AtendimentoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class AtendimentoServiceValidationTest {

    @Mock
    private AtendimentoRepository atendimentoRepository;

    @InjectMocks
    private AtendimentoService atendimentoService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    @DisplayName("Should successfully validate an active ENCAMINHADO atendimento")
    void shouldValidateEncaminhadoSuccessfully() {
        String token = "uuid-token-123";

        Client client = new Client();
        client.setName("Carlos Alberto");

        Clinic clinic = new Clinic();
        clinic.setName("Clinica Sao Lucas");
        clinic.setCnpj("12.345.678/0001-90");

        MedicalProcedure procedure = new MedicalProcedure();
        procedure.setId(5L);
        procedure.setName("Ultrassonografia");

        AtendimentoConsultaExame item = new AtendimentoConsultaExame();
        item.setMedicalProcedure(procedure);

        Atendimento atendimento = new Atendimento();
        atendimento.setId(10L);
        atendimento.setValidationToken(token);
        atendimento.setValidationCode("VAL-1234-ABCD");
        atendimento.setCodigoGuia(88812L);
        atendimento.setStatus(AtendimentoStatus.ENCAMINHADO);
        atendimento.setCliente(client);
        atendimento.setClinica(clinic);
        atendimento.setDataEmissao(LocalDateTime.now());
        atendimento.setItens(List.of(item));

        when(atendimentoRepository.findForValidationByIdentifier(token)).thenReturn(Optional.of(atendimento));

        AtendimentoValidationResponseDTO response = atendimentoService.validateEncaminhamento(token);

        assertNotNull(response);
        assertTrue(response.valid());
        assertEquals("VAL-1234-ABCD", response.validationCode());
        assertEquals(88812L, response.codigoGuia());
        assertEquals("Carlos Alberto", response.pacienteNome());
        assertEquals("Clinica Sao Lucas", response.clinicaNome());
        assertEquals("VÁLIDA / AUTÊNTICA", response.statusDescricao());
        assertEquals(1, response.itens().size());
        assertEquals("Ultrassonografia", response.itens().get(0).procedureName());
    }

    @Test
    @DisplayName("Should flag ABERTO atendimento as budget/unfinalized")
    void shouldFlagAbertoAtendimento() {
        String code = "VAL-9999-ZZZZ";

        Atendimento atendimento = new Atendimento();
        atendimento.setId(11L);
        atendimento.setValidationCode(code);
        atendimento.setStatus(AtendimentoStatus.ABERTO);

        when(atendimentoRepository.findForValidationByIdentifier(code)).thenReturn(Optional.of(atendimento));

        AtendimentoValidationResponseDTO response = atendimentoService.validateEncaminhamento(code);

        assertNotNull(response);
        assertFalse(response.valid());
        assertEquals("EMITIDA COMO ORÇAMENTO", response.statusDescricao());
    }

    @Test
    @DisplayName("Should throw 404 when token or code is not found")
    void shouldThrowNotFoundWhenIdentifierDoesNotExist() {
        when(atendimentoRepository.findForValidationByIdentifier("invalid-key")).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () ->
                atendimentoService.validateEncaminhamento("invalid-key")
        );
    }
}
