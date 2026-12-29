package com.petshop.service;

import com.petshop.domain.dto.AppointmentRequestDTO;
import com.petshop.domain.entity.Animal;
import com.petshop.domain.entity.Appointment;
import com.petshop.domain.entity.Tutor;
import com.petshop.domain.enums.AppointmentStatus;
import com.petshop.domain.enums.ServiceType;
import com.petshop.exception.InvalidAppointmentException;
import com.petshop.repository.AppointmentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private AppointmentAvailabilityService availabilityService;

    @Mock
    private AnimalService animalService;

    @Mock
    private TutorService tutorService;

    @InjectMocks
    private AppointmentService appointmentService;

    @Test
    void shouldScheduleAppointmentWithServicePriceAndScheduledStatus() {
        Tutor tutor = Tutor.builder().id(1L).name("Maria").build();
        Animal animal = Animal.builder().id(2L).name("Rex").tutor(tutor).build();
        LocalDateTime dateTime = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0);
        AppointmentRequestDTO dto = AppointmentRequestDTO.builder()
                .animalId(2L)
                .tutorId(1L)
                .scheduledDateTime(dateTime)
                .serviceType(ServiceType.BATH)
                .notes("Banho com shampoo neutro")
                .build();
        when(animalService.getAnimalById(2L)).thenReturn(animal);
        when(tutorService.getTutorById(1L)).thenReturn(tutor);
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment result = appointmentService.scheduleAppointment(dto);

        verify(availabilityService).validateAppointmentDateTime(dateTime, 2L);
        assertEquals(AppointmentStatus.SCHEDULED, result.getStatus());
        assertEquals(0, ServiceType.BATH.getPrice().compareTo(result.getPrice()));
        assertFalse(result.getCancellationFeeApplied());
    }

    @Test
    void shouldRejectSchedulingWhenAnimalDoesNotBelongToTutor() {
        Tutor owner = Tutor.builder().id(1L).name("Maria").build();
        Tutor otherTutor = Tutor.builder().id(99L).name("João").build();
        Animal animal = Animal.builder().id(2L).name("Rex").tutor(owner).build();
        AppointmentRequestDTO dto = AppointmentRequestDTO.builder()
                .animalId(2L)
                .tutorId(99L)
                .scheduledDateTime(LocalDateTime.now().plusDays(1).withHour(9).withMinute(0))
                .serviceType(ServiceType.BATH)
                .build();
        when(animalService.getAnimalById(2L)).thenReturn(animal);
        when(tutorService.getTutorById(99L)).thenReturn(otherTutor);

        assertThrows(InvalidAppointmentException.class,
                () -> appointmentService.scheduleAppointment(dto));
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void shouldCancelAppointmentWithMoreThanTwoHoursNoticeWithoutFee() {
        Appointment appointment = Appointment.builder()
                .id(10L)
                .scheduledDateTime(LocalDateTime.now().plusHours(5))
                .status(AppointmentStatus.SCHEDULED)
                .price(new BigDecimal("90.00"))
                .cancellationFeeApplied(false)
                .build();
        when(appointmentRepository.findWithAnimalAndTutorById(10L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment result = appointmentService.cancelAppointment(10L, "Imprevisto");

        assertEquals(AppointmentStatus.CANCELLED, result.getStatus());
        assertEquals("Imprevisto", result.getCancellationReason());
        assertFalse(result.getCancellationFeeApplied());
        assertNotNull(result.getCancelledAt());
    }

    @Test
    void shouldCancelWithinTwoHoursAndMarkFeeAsApplied() {
        Appointment appointment = Appointment.builder()
                .id(10L)
                .scheduledDateTime(LocalDateTime.now().plusMinutes(60))
                .status(AppointmentStatus.CONFIRMED)
                .price(new BigDecimal("90.00"))
                .cancellationFeeApplied(false)
                .build();
        when(appointmentRepository.findWithAnimalAndTutorById(10L)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment result = appointmentService.cancelAppointment(10L, "Imprevisto");

        assertEquals(AppointmentStatus.CANCELLED, result.getStatus());
        assertTrue(result.getCancellationFeeApplied());
        assertNotNull(result.getCancelledAt());
    }

    @Test
    void shouldRejectCancellationOfCompletedAppointment() {
        Appointment appointment = Appointment.builder()
                .id(10L)
                .scheduledDateTime(LocalDateTime.now().plusHours(5))
                .status(AppointmentStatus.COMPLETED)
                .price(new BigDecimal("90.00"))
                .build();
        when(appointmentRepository.findWithAnimalAndTutorById(10L)).thenReturn(Optional.of(appointment));

        assertThrows(IllegalStateException.class,
                () -> appointmentService.cancelAppointment(10L, "Imprevisto"));
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void shouldCalculateFiftyPercentCancellationFeeWithinTwoHours() {
        Appointment appointment = Appointment.builder()
                .id(10L)
                .scheduledDateTime(LocalDateTime.now().plusMinutes(60))
                .status(AppointmentStatus.SCHEDULED)
                .price(new BigDecimal("90.00"))
                .build();
        when(appointmentRepository.findWithAnimalAndTutorById(10L)).thenReturn(Optional.of(appointment));

        BigDecimal fee = appointmentService.calculateCancellationFee(10L);

        assertEquals(0, new BigDecimal("45.00").compareTo(fee));
    }

    @Test
    void shouldCalculateZeroCancellationFeeWithMoreThanTwoHoursNotice() {
        Appointment appointment = Appointment.builder()
                .id(10L)
                .scheduledDateTime(LocalDateTime.now().plusHours(5))
                .status(AppointmentStatus.SCHEDULED)
                .price(new BigDecimal("90.00"))
                .build();
        when(appointmentRepository.findWithAnimalAndTutorById(10L)).thenReturn(Optional.of(appointment));

        BigDecimal fee = appointmentService.calculateCancellationFee(10L);

        assertEquals(0, BigDecimal.ZERO.compareTo(fee));
    }

    @Test
    void shouldRejectStartingCompletedAppointment() {
        Appointment appointment = Appointment.builder()
                .id(10L)
                .scheduledDateTime(LocalDateTime.now().plusHours(5))
                .status(AppointmentStatus.COMPLETED)
                .build();
        when(appointmentRepository.findWithAnimalAndTutorById(10L)).thenReturn(Optional.of(appointment));

        assertThrows(IllegalStateException.class,
                () -> appointmentService.startAppointment(10L));
        verify(appointmentRepository, never()).save(any());
    }
}
