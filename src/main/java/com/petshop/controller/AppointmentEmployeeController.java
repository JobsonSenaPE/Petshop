package com.petshop.controller;

import com.petshop.domain.dto.AppointmentRequestDTO;
import com.petshop.domain.dto.AppointmentResponseDTO;
import com.petshop.domain.dto.CancellationRequestDTO;
import com.petshop.service.AppointmentAvailabilityService;
import com.petshop.service.AppointmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/employee/appointments")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class AppointmentEmployeeController {

    private final AppointmentService appointmentService;
    private final AppointmentAvailabilityService availabilityService;

    @PostMapping
    public ResponseEntity<AppointmentResponseDTO> scheduleAppointment(
            @Valid @RequestBody AppointmentRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.convertToResponseDTO(appointmentService.scheduleAppointment(dto)));
    }

    @GetMapping("/{appointmentId}")
    public AppointmentResponseDTO getAppointment(@PathVariable Long appointmentId) {
        return appointmentService.convertToResponseDTO(appointmentService.getAppointmentById(appointmentId));
    }

    @GetMapping("/tutor/{tutorId}")
    public List<AppointmentResponseDTO> getTutorAppointments(@PathVariable Long tutorId) {
        return appointmentService.getAppointmentsByTutor(tutorId).stream()
                .map(appointmentService::convertToResponseDTO)
                .toList();
    }

    @GetMapping("/date/{date}")
    public List<AppointmentResponseDTO> getAppointmentsByDate(@PathVariable LocalDate date) {
        return appointmentService.getAppointmentsByDate(date);
    }

    @GetMapping("/today/department/{department}")
    public List<AppointmentResponseDTO> getTodayAppointmentsByDepartment(@PathVariable String department) {
        return appointmentService.getTodayAppointmentsByDepartment(department);
    }

    @GetMapping("/date/{date}/department/{department}")
    public List<AppointmentResponseDTO> getAppointmentsByDateAndDepartment(
            @PathVariable LocalDate date,
            @PathVariable String department) {
        return appointmentService.getAppointmentsByDateAndDepartment(date, department);
    }

    @GetMapping("/departments")
    public List<String> getAvailableDepartments() {
        return List.of("BANHO", "TOSA", "VETERINÁRIO");
    }

    @GetMapping("/available-slots")
    public List<LocalDateTime> getAvailableSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to,
            @RequestParam(required = false) Long animalId) {
        return availabilityService.generateAvailableSlots(from, to, animalId);
    }

    @PutMapping("/{appointmentId}/confirm")
    public AppointmentResponseDTO confirmAppointment(@PathVariable Long appointmentId) {
        return appointmentService.convertToResponseDTO(appointmentService.confirmAppointment(appointmentId));
    }

    @PutMapping("/{appointmentId}/start")
    public AppointmentResponseDTO startAppointment(@PathVariable Long appointmentId) {
        return appointmentService.convertToResponseDTO(appointmentService.startAppointment(appointmentId));
    }

    @PutMapping("/{appointmentId}/complete")
    public AppointmentResponseDTO completeAppointment(@PathVariable Long appointmentId) {
        return appointmentService.convertToResponseDTO(appointmentService.completeAppointment(appointmentId));
    }

    @PostMapping("/{appointmentId}/cancel")
    public AppointmentResponseDTO cancelAppointment(
            @PathVariable Long appointmentId,
            @Valid @RequestBody CancellationRequestDTO dto) {
        return appointmentService.convertToResponseDTO(
                appointmentService.cancelAppointment(appointmentId, dto.getReason()));
    }
}
