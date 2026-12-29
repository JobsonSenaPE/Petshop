package com.petshop.service;

import com.petshop.domain.entity.ServiceRecord;
import com.petshop.exception.EntityNotFoundException;
import com.petshop.repository.ServiceRecordRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ServiceRecordService {

    private final ServiceRecordRepository serviceRecordRepository;
    private final TutorService tutorService;
    private final AnimalService animalService;

    public ServiceRecord getServiceRecord(Long id) {
        return serviceRecordRepository.findWithDetailsById(id)
                .orElseThrow(() -> new EntityNotFoundException("Registro de serviço não encontrado com ID: " + id));
    }

    public List<ServiceRecord> getServiceHistoryByAnimal(Long animalId) {
        animalService.getAnimalById(animalId);
        return serviceRecordRepository.findByAnimalIdOrderByRecordedAtDesc(animalId);
    }

    public List<ServiceRecord> getServiceHistoryByTutor(Long tutorId) {
        tutorService.getTutorById(tutorId);
        return serviceRecordRepository.findByTutorIdOrderByRecordedAtDesc(tutorId);
    }

    public List<ServiceRecord> getServiceHistoryByTutorSince(Long tutorId, LocalDateTime since) {
        tutorService.getTutorById(tutorId);
        return serviceRecordRepository.findServiceHistoryByTutor(tutorId, since);
    }

    public List<ServiceRecord> getServiceHistoryLastYear(Long tutorId) {
        return getServiceHistoryByTutorSince(tutorId, LocalDateTime.now().minus(365, ChronoUnit.DAYS));
    }

    public int getTotalAppointmentCountByTutor(Long tutorId) {
        tutorService.getTutorById(tutorId);
        return serviceRecordRepository.countAppointmentsByTutor(tutorId);
    }

    public List<ServiceRecord> getAllServiceRecords() {
        return serviceRecordRepository.findAll();
    }
}
