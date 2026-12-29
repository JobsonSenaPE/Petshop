package com.petshop.service;

import com.petshop.domain.dto.TutorDTO;
import com.petshop.domain.entity.Tutor;
import com.petshop.exception.EntityNotFoundException;
import com.petshop.repository.AppointmentRepository;
import com.petshop.repository.TutorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TutorServiceTest {

    @Mock
    private TutorRepository tutorRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private TutorService tutorService;

    @Test
    void shouldCreateTutorFromDto() {
        TutorDTO dto = TutorDTO.builder()
                .name("Maria Silva")
                .cpf("52998224725")
                .phone("81999998888")
                .email("maria@example.com")
                .build();
        when(tutorRepository.save(any(Tutor.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Tutor result = tutorService.createTutor(dto);

        ArgumentCaptor<Tutor> captor = ArgumentCaptor.forClass(Tutor.class);
        verify(tutorRepository).save(captor.capture());
        assertEquals("Maria Silva", captor.getValue().getName());
        assertEquals("52998224725", result.getCpf());
        assertEquals("maria@example.com", result.getEmail());
    }

    @Test
    void shouldThrowWhenTutorIdDoesNotExist() {
        when(tutorRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class, () -> tutorService.getTutorById(99L));
    }

    @Test
    void shouldThrowWhenTutorCpfDoesNotExist() {
        when(tutorRepository.findByCpf("00000000000")).thenReturn(Optional.empty());

        assertThrows(EntityNotFoundException.class,
                () -> tutorService.getTutorByCpf("00000000000"));
    }

    @Test
    void shouldKeepExistingEmailWhenUpdateDtoEmailIsNull() {
        Tutor existing = Tutor.builder()
                .id(1L)
                .name("Maria Silva")
                .cpf("52998224725")
                .phone("81999998888")
                .email("maria@example.com")
                .build();
        TutorDTO dto = TutorDTO.builder()
                .name("Maria S. Silva")
                .cpf("52998224725")
                .phone("81988887777")
                .email(null)
                .build();
        when(tutorRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(tutorRepository.save(any(Tutor.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Tutor result = tutorService.updateTutor(1L, dto);

        assertEquals("Maria S. Silva", result.getName());
        assertEquals("81988887777", result.getPhone());
        assertEquals("maria@example.com", result.getEmail());
    }
}
