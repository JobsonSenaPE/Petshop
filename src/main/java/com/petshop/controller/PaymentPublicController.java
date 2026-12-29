package com.petshop.controller;

import com.petshop.domain.dto.PaymentDTO;
import com.petshop.domain.entity.ServiceRecord;
import com.petshop.service.PaymentService;
import com.petshop.service.ServiceRecordService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Employee-facing payment registration and history. */
@RestController
@RequestMapping("/api/employee/payments")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class PaymentPublicController {

    private final PaymentService paymentService;
    private final ServiceRecordService serviceRecordService;

    @PostMapping
    public ResponseEntity<PaymentResponseDTO> processPayment(
            @Valid @RequestBody PaymentDTO paymentDTO,
            Authentication authentication) {
        ServiceRecord record = paymentService.processPayment(paymentDTO, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(convertToDTO(record));
    }

    @GetMapping("/tutor/{tutorId}/total-spent")
    public TotalSpentDTO getTotalSpentByTutor(@PathVariable Long tutorId) {
        return new TotalSpentDTO(
                paymentService.calculateTotalSpentByTutor(tutorId),
                paymentService.isTutorVIP(tutorId));
    }

    @GetMapping("/tutor/{tutorId}/history")
    public List<ServiceRecordDTO> getPaymentHistoryByTutor(@PathVariable Long tutorId) {
        return serviceRecordService.getServiceHistoryByTutor(tutorId).stream()
                .map(this::convertServiceRecordToDTO)
                .toList();
    }

    private PaymentResponseDTO convertToDTO(ServiceRecord record) {
        return PaymentResponseDTO.builder()
                .id(record.getId())
                .appointmentId(record.getAppointment().getId())
                .tutorName(record.getTutor().getName())
                .animalName(record.getAnimal().getName())
                .serviceType(record.getServiceType().getLabel())
                .paymentMethod(record.getPaymentMethod().getLabel())
                .amountPaid(record.getAmountPaid())
                .discountApplied(record.getDiscountApplied())
                .cancellationFee(record.getCancellationFee())
                .recordedAt(record.getRecordedAt())
                .employeeUsername(record.getEmployeeId())
                .build();
    }

    private ServiceRecordDTO convertServiceRecordToDTO(ServiceRecord record) {
        return ServiceRecordDTO.builder()
                .id(record.getId())
                .appointmentId(record.getAppointment().getId())
                .animalName(record.getAnimal().getName())
                .serviceType(record.getServiceType().getLabel())
                .paymentMethod(record.getPaymentMethod().getLabel())
                .amountPaid(record.getAmountPaid())
                .discountApplied(record.getDiscountApplied())
                .cancellationFee(record.getCancellationFee())
                .recordedAt(record.getRecordedAt())
                .employeeUsername(record.getEmployeeId())
                .build();
    }

    @Getter
    @AllArgsConstructor
    public static class TotalSpentDTO {
        private BigDecimal totalSpent;
        private Boolean vip;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class PaymentResponseDTO {
        private Long id;
        private Long appointmentId;
        private String tutorName;
        private String animalName;
        private String serviceType;
        private String paymentMethod;
        private BigDecimal amountPaid;
        private BigDecimal discountApplied;
        private BigDecimal cancellationFee;
        private LocalDateTime recordedAt;
        private String employeeUsername;
    }

    @Getter
    @Builder
    @AllArgsConstructor
    public static class ServiceRecordDTO {
        private Long id;
        private Long appointmentId;
        private String animalName;
        private String serviceType;
        private String paymentMethod;
        private BigDecimal amountPaid;
        private BigDecimal discountApplied;
        private BigDecimal cancellationFee;
        private LocalDateTime recordedAt;
        private String employeeUsername;
    }
}
