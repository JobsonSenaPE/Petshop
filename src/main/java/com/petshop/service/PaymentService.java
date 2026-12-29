package com.petshop.service;

import com.petshop.domain.dto.PaymentDTO;
import com.petshop.domain.entity.Appointment;
import com.petshop.domain.entity.ServiceRecord;
import com.petshop.domain.enums.AppointmentStatus;
import com.petshop.exception.DuplicateResourceException;
import com.petshop.repository.ServiceRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private final ServiceRecordRepository serviceRecordRepository;
    private final AppointmentService appointmentService;
    private final TutorService tutorService;

    public ServiceRecord processPayment(PaymentDTO paymentDTO) {
        return processPayment(paymentDTO, null);
    }

    public ServiceRecord processPayment(PaymentDTO paymentDTO, String employeeUsername) {
        Appointment appointment = appointmentService.getAppointmentById(paymentDTO.getAppointmentId());
        if (serviceRecordRepository.existsByAppointmentId(appointment.getId())) {
            throw new DuplicateResourceException("Este agendamento já possui pagamento registrado.");
        }

        BigDecimal discount = paymentDTO.getDiscount() == null
                ? BigDecimal.ZERO
                : paymentDTO.getDiscount().setScale(2, RoundingMode.HALF_UP);
        if (discount.signum() < 0) {
            throw new IllegalArgumentException("Desconto não pode ser negativo.");
        }

        BigDecimal cancellationFee = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal amountPaid;
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            if (!Boolean.TRUE.equals(appointment.getCancellationFeeApplied())) {
                throw new IllegalStateException("Agendamento cancelado sem taxa não possui valor a pagar.");
            }
            if (discount.signum() > 0) {
                throw new IllegalArgumentException("Desconto não se aplica à taxa de cancelamento.");
            }
            cancellationFee = appointmentService.calculateCancellationFee(appointment);
            amountPaid = cancellationFee;
        } else if (appointment.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new IllegalStateException("Agendamento com ausência não pode receber pagamento por este fluxo.");
        } else {
            if (discount.compareTo(appointment.getPrice()) > 0) {
                throw new IllegalArgumentException("Desconto não pode ser maior que o preço do serviço.");
            }
            amountPaid = appointment.getPrice().subtract(discount).setScale(2, RoundingMode.HALF_UP);
        }

        ServiceRecord record = ServiceRecord.builder()
                .appointment(appointment)
                .animal(appointment.getAnimal())
                .tutor(appointment.getTutor())
                .serviceType(appointment.getServiceType())
                .paymentMethod(paymentDTO.getPaymentMethod())
                .amountPaid(amountPaid)
                .discountApplied(discount)
                .cancellationFee(cancellationFee)
                .notes(trimToNull(paymentDTO.getNotes()))
                .employeeId(employeeUsername)
                .build();
        ServiceRecord saved = serviceRecordRepository.save(record);
        appointmentService.markCompletedAfterPayment(appointment);
        return saved;
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateTotalSpentByTutor(Long tutorId) {
        tutorService.getTutorById(tutorId);
        return serviceRecordRepository.findByTutorIdOrderByRecordedAtDesc(tutorId).stream()
                .map(ServiceRecord::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public boolean isTutorVIP(Long tutorId) {
        return calculateTotalSpentByTutor(tutorId).compareTo(new BigDecimal("1000.00")) >= 0;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
