package com.petshop.repository;

import com.petshop.domain.entity.Appointment;
import com.petshop.domain.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @EntityGraph(attributePaths = {"animal", "tutor"})
    Optional<Appointment> findWithAnimalAndTutorById(Long id);

    List<Appointment> findByAnimalIdAndStatusIn(Long animalId, Collection<AppointmentStatus> statuses);

    @EntityGraph(attributePaths = {"animal", "tutor"})
    List<Appointment> findByTutorIdOrderByScheduledDateTimeDesc(Long tutorId);

    @EntityGraph(attributePaths = {"animal", "tutor"})
    List<Appointment> findByScheduledDateTimeBetweenOrderByScheduledDateTimeAsc(
            LocalDateTime start, LocalDateTime end);

    boolean existsByAnimalId(Long animalId);

    boolean existsByTutorId(Long tutorId);
}
