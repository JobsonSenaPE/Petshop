package com.petshop.service;

import com.petshop.domain.entity.Appointment;
import com.petshop.domain.enums.AppointmentStatus;
import com.petshop.exception.InvalidAppointmentException;
import com.petshop.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AppointmentAvailabilityService {

    private final AppointmentRepository appointmentRepository;

    static final LocalTime BUSINESS_START = LocalTime.of(8, 0);
    static final LocalTime BUSINESS_END = LocalTime.of(20, 0);
    static final LocalTime LUNCH_START = LocalTime.of(12, 0);
    static final LocalTime LUNCH_END = LocalTime.of(13, 0);
    static final Duration APPOINTMENT_BLOCK = Duration.ofHours(2);
    private static final List<AppointmentStatus> ACTIVE_STATUSES = List.of(
            AppointmentStatus.SCHEDULED,
            AppointmentStatus.CONFIRMED,
            AppointmentStatus.IN_PROGRESS
    );

    public void validateAppointmentDateTime(LocalDateTime dateTime, Long animalId) {
        validateBusinessHours(dateTime);
        if (animalId != null) {
            validateIntervalBetweenAppointments(dateTime, animalId);
        }
    }

    private void validateBusinessHours(LocalDateTime dateTime) {
        LocalTime start = dateTime.toLocalTime();
        LocalTime end = start.plus(APPOINTMENT_BLOCK);
        boolean outsideBusinessHours = start.isBefore(BUSINESS_START) || end.isAfter(BUSINESS_END);
        boolean overlapsLunch = start.isBefore(LUNCH_END) && end.isAfter(LUNCH_START);
        if (outsideBusinessHours || overlapsLunch) {
            throw InvalidAppointmentException.businessHourViolation();
        }
    }

    private void validateIntervalBetweenAppointments(LocalDateTime dateTime, Long animalId) {
        LocalDateTime twoHoursBefore = dateTime.minus(APPOINTMENT_BLOCK);
        LocalDateTime twoHoursAfter = dateTime.plus(APPOINTMENT_BLOCK);
        List<Appointment> existing = appointmentRepository.findByAnimalIdAndStatusIn(animalId, ACTIVE_STATUSES);
        for (Appointment appointment : existing) {
            LocalDateTime existingTime = appointment.getScheduledDateTime();
            if (existingTime.isAfter(twoHoursBefore) && existingTime.isBefore(twoHoursAfter)) {
                throw InvalidAppointmentException.twoHourIntervalViolation(dateTime);
            }
        }
    }

    public List<LocalDateTime> generateAvailableSlots(LocalDateTime from, LocalDateTime to) {
        return generateAvailableSlots(from, to, null);
    }

    public List<LocalDateTime> generateAvailableSlots(LocalDateTime from, LocalDateTime to, Long animalId) {
        if (from == null || to == null || !to.isAfter(from)) {
            throw new IllegalArgumentException("O período de consulta deve ter início anterior ao fim.");
        }
        if (Duration.between(from, to).toDays() > 31) {
            throw new IllegalArgumentException("Consulte no máximo 31 dias por vez.");
        }

        LocalDateTime earliest = LocalDateTime.now();
        List<LocalDateTime> slots = new ArrayList<>();
        LocalDate day = from.toLocalDate();
        while (!day.isAfter(to.toLocalDate())) {
            LocalDateTime candidate = LocalDateTime.of(day, BUSINESS_START);
            LocalDateTime lastStart = LocalDateTime.of(day, BUSINESS_END).minus(APPOINTMENT_BLOCK);
            while (!candidate.isAfter(lastStart)) {
                if (!candidate.isBefore(from)
                        && candidate.isBefore(to)
                        && candidate.isAfter(earliest)
                        && isWithinBusinessBlock(candidate)
                        && !hasAnimalConflict(candidate, animalId)) {
                    slots.add(candidate);
                }
                candidate = candidate.plusMinutes(30);
            }
            day = day.plusDays(1);
        }
        return slots;
    }

    private boolean isWithinBusinessBlock(LocalDateTime dateTime) {
        try {
            validateBusinessHours(dateTime);
            return true;
        } catch (InvalidAppointmentException ex) {
            return false;
        }
    }

    private boolean hasAnimalConflict(LocalDateTime candidate, Long animalId) {
        if (animalId == null) {
            return false;
        }
        try {
            validateIntervalBetweenAppointments(candidate, animalId);
            return false;
        } catch (InvalidAppointmentException ex) {
            return true;
        }
    }
}
