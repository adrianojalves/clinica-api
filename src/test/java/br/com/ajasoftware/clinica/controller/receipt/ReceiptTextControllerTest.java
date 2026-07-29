package br.com.ajasoftware.clinica.controller.receipt;

import br.com.ajasoftware.clinica.domain.dto.receipt.ReceiptTextRequestDTO;
import br.com.ajasoftware.clinica.domain.dto.receipt.ReceiptTextResponseDTO;
import br.com.ajasoftware.clinica.repository.UserRepository;
import br.com.ajasoftware.clinica.service.receipt.ReceiptTextService;
import br.com.ajasoftware.clinica.service.security.TokenService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReceiptTextController.class)
@AutoConfigureMockMvc(addFilters = false)
class ReceiptTextControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ReceiptTextService receiptTextService;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    @DisplayName("Should return 200 OK when retrieving receipt text")
    @WithMockUser
    void shouldRetrieveReceiptTextSuccessfully() throws Exception {
        ReceiptTextResponseDTO response = new ReceiptTextResponseDTO(0L, "Receipt text with {valor_total}");

        Mockito.when(receiptTextService.getReceiptText()).thenReturn(response);

        mockMvc.perform(get("/api/clinica/receipt-text")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(0L))
                .andExpect(jsonPath("$.text").value("Receipt text with {valor_total}"));
    }

    @Test
    @DisplayName("Should return 200 OK and updated text when saving new receipt text")
    @WithMockUser
    void shouldUpdateReceiptTextSuccessfully() throws Exception {
        ReceiptTextRequestDTO request = new ReceiptTextRequestDTO("New receipt text");
        ReceiptTextResponseDTO response = new ReceiptTextResponseDTO(0L, "New receipt text");

        Mockito.when(receiptTextService.updateReceiptText(any(ReceiptTextRequestDTO.class))).thenReturn(response);

        mockMvc.perform(put("/api/clinica/receipt-text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(0L))
                .andExpect(jsonPath("$.text").value("New receipt text"));
    }

    @Test
    @DisplayName("Should return 400 Bad Request when request body is blank")
    @WithMockUser
    void shouldReturnBadRequestWhenTextIsBlank() throws Exception {
        ReceiptTextRequestDTO request = new ReceiptTextRequestDTO("   ");

        mockMvc.perform(put("/api/clinica/receipt-text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .with(csrf()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$[0].field").value("text"))
                .andExpect(jsonPath("$[0].message").value("O texto do recibo não pode estar em branco."));
    }

    @Test
    @DisplayName("Should return 200 OK and list of receipt tags as string values")
    @WithMockUser
    void shouldReturnReceiptTagsSuccessfully() throws Exception {
        mockMvc.perform(get("/api/clinica/receipt-text/tags")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0]").value("valor_total"))
                .andExpect(jsonPath("$[1]").value("data"))
                .andExpect(jsonPath("$[2]").value("nome_cliente"))
                .andExpect(jsonPath("$[3]").value("nome_empresa"))
                .andExpect(jsonPath("$[4]").value("nome_extenso"));
    }
}
