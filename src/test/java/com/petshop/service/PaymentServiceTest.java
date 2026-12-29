package com.petshop.service;

import com.petshop.domain.dto.PaymentDTO;
import com.petshop.domain.entity.Animal;
import com.petshop.domain.entity.Appointment;
import com.petshop.domain.entity.ServiceRecord;
import com.petshop.domain.entity.Tutor;
import com.petshop.domain.enums.AppointmentStatus;
import com.petshop.domain.enums.PaymentMethod;
import com.petshop.domain.enums.ServiceType;
import com.petshop.exception.DuplicateResourceException;
import com.petshop.repository.ServiceRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private ServiceRecordRepository serviceRecordRepository;

    @Mock
    private AppointmentService appointmentService;

    @Mock
    private TutorService tutorService;

    @InjectMocks
    private PaymentService paymentService;

    private Appointment appointment;

    @BeforeEach
    void setUp() {
        Tutor tutor = Tutor.builder().id(1L).name("Maria").build();
        Animal animal = Animal.builder().id(2L).name("Rex").tutor(tutor).build();
        appointment = Appointment.builder()
                .id(10L)
                .tutor(tutor)
                .animal(animal)
                .serviceType(ServiceType.BATH)
                .status(AppointmentStatus.IN_PROGRESS)
                .price(new BigDecimal("45.00"))
                .cancellationFeeApplied(false)
                .build();
        when(appointmentService.getAppointmentById(10L)).thenReturn(appointment);
    }

    @Test
    void shouldCalculateAmountFromAppointmentPriceMinusDiscount() {
        PaymentDTO dto = PaymentDTO.builder()
                .appointmentId(10L)
                .paymentMethod(PaymentMethod.PIX)
                .discount(new BigDecimal("5.00"))
                .build();
        when(serviceRecordRepository.save(any(ServiceRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ServiceRecord result = paymentService.processPayment(dto, "admin");

        assertEquals(0, new BigDecimal("40.00").compareTo(result.getAmountPaid()));
        assertEquals("admin", result.getEmployeeId());
        verify(appointmentService).markCompletedAfterPayment(appointment);
    }

    @Test
    void shouldRejectDiscountGreaterThanPrice() {
        PaymentDTO dto = PaymentDTO.builder()
                .appointmentId(10L)
                .paymentMethod(PaymentMethod.CASH)
                .discount(new BigDecimal("46.00"))
                .build();

        assertThrows(IllegalArgumentException.class, () -> paymentService.processPayment(dto, "admin"));
        verify(serviceRecordRepository, never()).save(any());
    }

    @Test
    void shouldRejectDuplicatePayment() {
        PaymentDTO dto = PaymentDTO.builder()
                .appointmentId(10L)
                .paymentMethod(PaymentMethod.PIX)
                .build();
        when(serviceRecordRepository.existsByAppointmentId(10L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> paymentService.processPayment(dto, "admin"));
        verify(serviceRecordRepository, never()).save(any());
    }

    @Test
    void shouldChargeOnlyCancellationFeeForCancelledAppointment() {
        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointment.setCancellationFeeApplied(true);
        PaymentDTO dto = PaymentDTO.builder()
                .appointmentId(10L)
                .paymentMethod(PaymentMethod.PIX)
                .build();
        when(appointmentService.calculateCancellationFee(appointment)).thenReturn(new BigDecimal("22.50"));
        when(serviceRecordRepository.save(any(ServiceRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ServiceRecord result = paymentService.processPayment(dto, "admin");

        assertEquals(0, new BigDecimal("22.50").compareTo(result.getAmountPaid()));
        assertEquals(0, new BigDecimal("22.50").compareTo(result.getCancellationFee()));
    }
}
