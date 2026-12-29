package com.petshop.service;

import com.petshop.domain.dto.AppointmentRequestDTO;
import com.petshop.domain.dto.AppointmentResponseDTO;
import com.petshop.domain.entity.Animal;
import com.petshop.domain.entity.Appointment;
import com.petshop.domain.entity.Tutor;
import com.petshop.domain.enums.AppointmentStatus;
import com.petshop.exception.EntityNotFoundException;
import com.petshop.exception.InvalidAppointmentException;
import com.petshop.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final AppointmentAvailabilityService availabilityService;
    private final AnimalService animalService;
    private final TutorService tutorService;

    private static final long CANCELLATION_NOTICE_MINUTES = 120;
    private static final BigDecimal CANCELLATION_FEE_RATE = new BigDecimal("0.50");

    public Appointment scheduleAppointment(AppointmentRequestDTO dto) {
        if (dto.getScheduledDateTime() == null || !dto.getScheduledDateTime().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Data e hora do agendamento devem estar no futuro.");
        }
        Animal animal = animalService.getAnimalById(dto.getAnimalId());
        Tutor tutor = tutorService.getTutorById(dto.getTutorId());
        if (!animal.getTutor().getId().equals(tutor.getId())) {
            throw InvalidAppointmentException.animalDoesNotBelongToTutor(dto.getAnimalId(), dto.getTutorId());
        }
        availabilityService.validateAppointmentDateTime(dto.getScheduledDateTime(), dto.getAnimalId());

        Appointment appointment = Appointment.builder()
                .animal(animal)
                .tutor(tutor)
                .scheduledDateTime(dto.getScheduledDateTime())
                .serviceType(dto.getServiceType())
                .status(AppointmentStatus.SCHEDULED)
                .price(dto.getServiceType().getPrice())
                .notes(trimToNull(dto.getNotes()))
                .cancellationFeeApplied(false)
                .build();
        return appointmentRepository.save(appointment);
    }

    @Transactional(readOnly = true)
    public Appointment getAppointmentById(Long id) {
        return appointmentRepository.findWithAnimalAndTutorById(id)
                .orElseThrow(() -> EntityNotFoundException.appointmentNotFound(id));
    }

    @Transactional(readOnly = true)
    public List<Appointment> getAppointmentsByTutor(Long tutorId) {
        tutorService.getTutorById(tutorId);
        return appointmentRepository.findByTutorIdOrderByScheduledDateTimeDesc(tutorId);
    }

    @Transactional(readOnly = true)
    public List<Appointment> getAppointmentsByAnimal(Long animalId) {
        animalService.getAnimalById(animalId);
        return appointmentRepository.findByAnimalIdAndStatusIn(animalId, List.of(
                AppointmentStatus.SCHEDULED,
                AppointmentStatus.CONFIRMED,
                AppointmentStatus.IN_PROGRESS
        ));
    }

    public Appointment confirmAppointment(Long appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new IllegalStateException("Somente agendamentos agendados podem ser confirmados.");
        }
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        return appointmentRepository.save(appointment);
    }

    public Appointment startAppointment(Long appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment.getStatus() != AppointmentStatus.SCHEDULED
                && appointment.getStatus() != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Agendamento com status " + appointment.getStatus().getLabel() + " não pode ser iniciado.");
        }
        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        return appointmentRepository.save(appointment);
    }

    public Appointment completeAppointment(Long appointmentId) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("Somente atendimentos em andamento podem ser concluídos.");
        }
        appointment.setStatus(AppointmentStatus.COMPLETED);
        return appointmentRepository.save(appointment);
    }

    public Appointment markCompletedAfterPayment(Appointment appointment) {
        if (appointment.getStatus() == AppointmentStatus.SCHEDULED
                || appointment.getStatus() == AppointmentStatus.CONFIRMED
                || appointment.getStatus() == AppointmentStatus.IN_PROGRESS) {
            appointment.setStatus(AppointmentStatus.COMPLETED);
            return appointmentRepository.save(appointment);
        }
        return appointment;
    }

    public Appointment cancelAppointment(Long appointmentId, String reason) {
        Appointment appointment = getAppointmentById(appointmentId);
        if (!appointment.getStatus().isCancellable()) {
            throw new IllegalStateException(
                    "Agendamento com status " + appointment.getStatus().getLabel() + " não pode ser cancelado.");
        }
        long minutesUntilAppointment = ChronoUnit.MINUTES.between(
                LocalDateTime.now(), appointment.getScheduledDateTime());
        appointment.setCancellationFeeApplied(minutesUntilAppointment < CANCELLATION_NOTICE_MINUTES);
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancelledAt(LocalDateTime.now());
        appointment.setCancellationReason(reason == null ? null : reason.trim());
        return appointmentRepository.save(appointment);
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateCancellationFee(Long appointmentId) {
        return calculateCancellationFee(getAppointmentById(appointmentId));
    }

    public BigDecimal calculateCancellationFee(Appointment appointment) {
        boolean feeApplies = Boolean.TRUE.equals(appointment.getCancellationFeeApplied())
                || (appointment.getStatus().isCancellable()
                && ChronoUnit.MINUTES.between(LocalDateTime.now(), appointment.getScheduledDateTime())
                < CANCELLATION_NOTICE_MINUTES);
        if (!feeApplies) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return appointment.getPrice().multiply(CANCELLATION_FEE_RATE).setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponseDTO> getAppointmentsByDate(LocalDate date) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay().minusNanos(1);
        return appointmentRepository.findByScheduledDateTimeBetweenOrderByScheduledDateTimeAsc(start, end)
                .stream().map(this::convertToResponseDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponseDTO> getAppointmentsByDateAndDepartment(LocalDate date, String department) {
        String normalizedDepartment = normalizeDepartment(department);
        return getAppointmentsByDate(date).stream()
                .filter(appointment -> appointment.getDepartment().equals(normalizedDepartment))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponseDTO> getTodayAppointmentsByDepartment(String department) {
        return getAppointmentsByDateAndDepartment(LocalDate.now(), department).stream()
                .filter(appointment -> List.of(
                        AppointmentStatus.SCHEDULED,
                        AppointmentStatus.CONFIRMED,
                        AppointmentStatus.IN_PROGRESS).contains(appointment.getStatus()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponseDTO> getAllAppointmentsDTO() {
        return appointmentRepository.findAll().stream().map(this::convertToResponseDTO).toList();
    }

    public AppointmentResponseDTO convertToResponseDTO(Appointment appointment) {
        return AppointmentResponseDTO.builder()
                .id(appointment.getId())
                .animalId(appointment.getAnimal().getId())
                .animalName(appointment.getAnimal().getName())
                .tutorId(appointment.getTutor().getId())
                .tutorName(appointment.getTutor().getName())
                .scheduledDateTime(appointment.getScheduledDateTime())
                .serviceType(appointment.getServiceType())
                .status(appointment.getStatus())
                .price(appointment.getPrice())
                .notes(appointment.getNotes())
                .createdAt(appointment.getCreatedAt())
                .department(appointment.getServiceType().getDepartment())
                .cancellationFeeApplied(Boolean.TRUE.equals(appointment.getCancellationFeeApplied()))
                .cancellationFee(calculateCancellationFee(appointment))
                .build();
    }

    static String normalizeDepartment(String department) {
        if (department == null || department.isBlank()) {
            throw new IllegalArgumentException("Departamento é obrigatório.");
        }
        String normalized = department.trim().toUpperCase(Locale.ROOT);
        if (!List.of("BANHO", "TOSA", "VETERINÁRIO", "VETERINARIO").contains(normalized)) {
            throw new IllegalArgumentException("Departamento inválido: " + department);
        }
        return normalized.equals("VETERINARIO") ? "VETERINÁRIO" : normalized;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
