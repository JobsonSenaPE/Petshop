package com.petshop.service;

import com.petshop.domain.dto.AnimalDTO;
import com.petshop.domain.entity.Animal;
import com.petshop.domain.entity.Tutor;
import com.petshop.exception.EntityNotFoundException;
import com.petshop.repository.AnimalRepository;
import com.petshop.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AnimalService {

    private final AnimalRepository animalRepository;
    private final AppointmentRepository appointmentRepository;
    private final TutorService tutorService;

    public Animal createAnimal(AnimalDTO dto) {
        Tutor tutor = tutorService.getTutorById(dto.getTutorId());
        Animal animal = Animal.builder()
                .name(dto.getName().trim())
                .species(dto.getSpecies())
                .breed(dto.getBreed().trim())
                .age(dto.getAge())
                .weight(dto.getWeight())
                .observations(trimToNull(dto.getObservations()))
                .tutor(tutor)
                .build();
        return animalRepository.save(animal);
    }

    public Animal updateAnimal(Long id, AnimalDTO dto) {
        Animal animal = getAnimalById(id);
        Tutor tutor = tutorService.getTutorById(dto.getTutorId());
        animal.setName(dto.getName().trim());
        animal.setSpecies(dto.getSpecies());
        animal.setBreed(dto.getBreed().trim());
        animal.setAge(dto.getAge());
        animal.setWeight(dto.getWeight());
        animal.setObservations(trimToNull(dto.getObservations()));
        animal.setTutor(tutor);
        return animalRepository.save(animal);
    }

    @Transactional(readOnly = true)
    public Animal getAnimalById(Long id) {
        return animalRepository.findWithTutorById(id)
                .orElseThrow(() -> EntityNotFoundException.animalNotFound(id));
    }

    @Transactional(readOnly = true)
    public List<Animal> getAnimalsByTutor(Long tutorId) {
        tutorService.getTutorById(tutorId);
        return animalRepository.findByTutorId(tutorId);
    }

    @Transactional(readOnly = true)
    public List<Animal> getAllAnimals() {
        return animalRepository.findAllByOrderByNameAsc();
    }

    public void deleteAnimal(Long id) {
        Animal animal = getAnimalById(id);
        if (appointmentRepository.existsByAnimalId(id)) {
            throw new IllegalStateException("Animal possui agendamentos e não pode ser excluído; o histórico deve ser preservado.");
        }
        animalRepository.delete(animal);
    }

    @Transactional(readOnly = true)
    public List<AnimalDTO> getAllAnimalsDTO() {
        return getAllAnimals().stream().map(AnimalService::convertToDTO).toList();
    }

    public static AnimalDTO convertToDTO(Animal animal) {
        return AnimalDTO.builder()
                .id(animal.getId())
                .name(animal.getName())
                .species(animal.getSpecies())
                .breed(animal.getBreed())
                .age(animal.getAge())
                .weight(animal.getWeight())
                .observations(animal.getObservations())
                .tutorId(animal.getTutor().getId())
                .build();
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
