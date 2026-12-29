package com.petshop.service;

import com.petshop.domain.entity.Appointment;
import com.petshop.domain.enums.AppointmentStatus;
import com.petshop.exception.InvalidAppointmentException;
import com.petshop.repository.AppointmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentAvailabilityServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @InjectMocks
    private AppointmentAvailabilityService availabilityService;

    @Test
    void shouldRejectAppointmentBeforeBusinessHours() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 1, 10, 7, 59);

        assertThrows(InvalidAppointmentException.class,
                () -> availabilityService.validateAppointmentDateTime(dateTime, 1L));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void shouldRejectAppointmentAtOrAfterBusinessEnd() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 1, 10, 20, 0);

        assertThrows(InvalidAppointmentException.class,
                () -> availabilityService.validateAppointmentDateTime(dateTime, 1L));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void shouldRejectAppointmentDuringLunchBreak() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 1, 10, 12, 30);

        assertThrows(InvalidAppointmentException.class,
                () -> availabilityService.validateAppointmentDateTime(dateTime, 1L));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void shouldRejectAppointmentThatOverlapsLunchBreak() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 1, 10, 11, 0);

        assertThrows(InvalidAppointmentException.class,
                () -> availabilityService.validateAppointmentDateTime(dateTime, 1L));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void shouldRejectAppointmentThatEndsAfterBusinessHours() {
        LocalDateTime dateTime = LocalDateTime.of(2026, 1, 10, 18, 1);

        assertThrows(InvalidAppointmentException.class,
                () -> availabilityService.validateAppointmentDateTime(dateTime, 1L));
        verifyNoInteractions(appointmentRepository);
    }

    @Test
    void shouldRejectAppointmentWithinTwoHoursOfExistingOneForSameAnimal() {
        LocalDateTime requested = LocalDateTime.of(2026, 1, 10, 15, 0);
        Appointment existing = Appointment.builder()
                .id(10L)
                .scheduledDateTime(LocalDateTime.of(2026, 1, 10, 16, 0))
                .status(AppointmentStatus.SCHEDULED)
                .build();
        when(appointmentRepository.findByAnimalIdAndStatusIn(eq(1L), anyList()))
                .thenReturn(List.of(existing));

        assertThrows(InvalidAppointmentException.class,
                () -> availabilityService.validateAppointmentDateTime(requested, 1L));
    }

    @Test
    void shouldAcceptAppointmentExactlyTwoHoursAfterExistingOne() {
        LocalDateTime requested = LocalDateTime.of(2026, 1, 10, 15, 0);
        Appointment existing = Appointment.builder()
                .id(10L)
                .scheduledDateTime(LocalDateTime.of(2026, 1, 10, 13, 0))
                .status(AppointmentStatus.CONFIRMED)
                .build();
        when(appointmentRepository.findByAnimalIdAndStatusIn(eq(1L), anyList()))
                .thenReturn(List.of(existing));

        assertDoesNotThrow(() -> availabilityService.validateAppointmentDateTime(requested, 1L));
    }

    @Test
    void shouldAcceptAppointmentInBusinessHoursWithoutConflicts() {
        LocalDateTime requested = LocalDateTime.of(2026, 1, 10, 9, 0);
        when(appointmentRepository.findByAnimalIdAndStatusIn(eq(1L), anyList()))
                .thenReturn(List.of());

        assertDoesNotThrow(() -> availabilityService.validateAppointmentDateTime(requested, 1L));
    }
}
