package com.petshop.controller;

import com.petshop.domain.enums.ServiceType;
import com.petshop.service.AppointmentAvailabilityService;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/** Public catalog only: no personal, appointment or payment data is exposed here. */
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class AppointmentPublicController {

    private final AppointmentAvailabilityService availabilityService;

    @GetMapping("/services")
    public List<ServiceTypeResponse> getAvailableServices() {
        return Arrays.stream(ServiceType.values())
                .map(service -> new ServiceTypeResponse(
                        service.name(),
                        service.getLabel(),
                        service.getPrice(),
                        service.getCategory(),
                        service.getDepartment()))
                .toList();
    }

    @GetMapping("/available-slots")
    public List<LocalDateTime> getAvailableSlots(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to) {
        return availabilityService.generateAvailableSlots(from, to);
    }

    @Getter
    @AllArgsConstructor
    public static class ServiceTypeResponse {
        private String code;
        private String label;
        private BigDecimal price;
        private String category;
        private String department;
    }
}
