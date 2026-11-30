package br.com.ajasoftware.clinica.service.doctors;

import br.com.ajasoftware.clinica.domain.dto.clinics.AddressDataDTO;
import br.com.ajasoftware.clinica.domain.dto.doctors.DoctorRequestDTO;
import br.com.ajasoftware.clinica.domain.dto.doctors.DoctorResponseDTO;
import br.com.ajasoftware.clinica.domain.dto.doctors.DoctorUpdateDTO;
import br.com.ajasoftware.clinica.domain.entity.address.Address;
import br.com.ajasoftware.clinica.domain.entity.doctors.Doctor;
import br.com.ajasoftware.clinica.repository.DoctorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorServiceTest {

    @Mock
    private DoctorRepository doctorRepository;

    @InjectMocks
    private DoctorService doctorService;

    private AddressDataDTO addressDTO;

    @BeforeEach
    void setUp() {
        addressDTO = new AddressDataDTO(
                "Rua das Flores",
                "Centro",
                "45000000",
                "100",
                "Sala 1",
                "Vitória da Conquista",
                "BA"
        );
    }

    @Test
    @DisplayName("Should create doctor successfully when CRM is null")
    void shouldCreateDoctorWithNullCrm() {
        DoctorRequestDTO request = new DoctorRequestDTO("Dr. Silva", null, addressDTO);

        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> {
            Doctor saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        DoctorResponseDTO response = doctorService.create(request);

        assertNotNull(response);
        assertEquals("Dr. Silva", response.name());
        assertNull(response.crm());

        ArgumentCaptor<Doctor> captor = ArgumentCaptor.forClass(Doctor.class);
        verify(doctorRepository).save(captor.capture());
        assertNull(captor.getValue().getCrm());
        verify(doctorRepository, never()).existsByCrm(any());
    }

    @Test
    @DisplayName("Should create doctor successfully when CRM is blank and store null")
    void shouldCreateDoctorWithBlankCrmAndStoreNull() {
        DoctorRequestDTO request = new DoctorRequestDTO("Dr. Silva", "   ", addressDTO);

        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> {
            Doctor saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        DoctorResponseDTO response = doctorService.create(request);

        assertNotNull(response);
        assertNull(response.crm());

        ArgumentCaptor<Doctor> captor = ArgumentCaptor.forClass(Doctor.class);
        verify(doctorRepository).save(captor.capture());
        assertNull(captor.getValue().getCrm());
        verify(doctorRepository, never()).existsByCrm(any());
    }

    @Test
    @DisplayName("Should create doctor successfully when CRM is provided")
    void shouldCreateDoctorWithValidCrm() {
        DoctorRequestDTO request = new DoctorRequestDTO("Dr. Silva", " 12345-BA ", addressDTO);

        when(doctorRepository.existsByCrm("12345-BA")).thenReturn(false);
        when(doctorRepository.save(any(Doctor.class))).thenAnswer(invocation -> {
            Doctor saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        DoctorResponseDTO response = doctorService.create(request);

        assertNotNull(response);
        assertEquals("12345-BA", response.crm());

        ArgumentCaptor<Doctor> captor = ArgumentCaptor.forClass(Doctor.class);
        verify(doctorRepository).save(captor.capture());
        assertEquals("12345-BA", captor.getValue().getCrm());
        verify(doctorRepository).existsByCrm("12345-BA");
    }

    @Test
    @DisplayName("Should throw CONFLICT when creating doctor with already existing CRM")
    void shouldThrowConflictWhenCrmAlreadyExistsOnCreate() {
        DoctorRequestDTO request = new DoctorRequestDTO("Dr. Silva", "12345-BA", addressDTO);
        when(doctorRepository.existsByCrm("12345-BA")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> doctorService.create(request)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertTrue(exception.getReason().contains("CRM"));
        verify(doctorRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should update doctor with null or blank CRM")
    void shouldUpdateDoctorWithBlankCrm() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        doctor.setName("Dr. Antigo");
        doctor.setCrm("99999-BA");
        doctor.setAddress(new Address("Rua 1", "Bairro 1", "45000000", "1", "", "Cidade", "BA"));

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));

        DoctorUpdateDTO updateDTO = new DoctorUpdateDTO("Dr. Novo", "   ", addressDTO);
        DoctorResponseDTO response = doctorService.update(1L, updateDTO);

        assertNotNull(response);
        assertEquals("Dr. Novo", response.name());
        assertNull(response.crm());
        assertNull(doctor.getCrm());
        verify(doctorRepository, never()).existsByCrm(any());
    }

    @Test
    @DisplayName("Should throw CONFLICT when updating doctor with duplicate CRM belonging to another doctor")
    void shouldThrowConflictWhenUpdatingWithDuplicateCrm() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        doctor.setName("Dr. Antigo");
        doctor.setCrm("11111-BA");
        doctor.setAddress(new Address("Rua 1", "Bairro 1", "45000000", "1", "", "Cidade", "BA"));

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));
        when(doctorRepository.existsByCrm("22222-BA")).thenReturn(true);

        DoctorUpdateDTO updateDTO = new DoctorUpdateDTO("Dr. Novo", "22222-BA", addressDTO);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> doctorService.update(1L, updateDTO)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    @DisplayName("Should allow updating doctor keeping the same CRM without conflict")
    void shouldAllowUpdatingWithSameCrm() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        doctor.setName("Dr. Antigo");
        doctor.setCrm("11111-BA");
        doctor.setAddress(new Address("Rua 1", "Bairro 1", "45000000", "1", "", "Cidade", "BA"));

        when(doctorRepository.findById(1L)).thenReturn(Optional.of(doctor));

        DoctorUpdateDTO updateDTO = new DoctorUpdateDTO("Dr. Novo", "11111-ba", addressDTO);
        DoctorResponseDTO response = doctorService.update(1L, updateDTO);

        assertNotNull(response);
        assertEquals("11111-ba", response.crm());
        verify(doctorRepository, never()).existsByCrm(any());
    }
}
