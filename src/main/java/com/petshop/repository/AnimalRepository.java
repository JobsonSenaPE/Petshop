package com.petshop.repository;

import com.petshop.domain.entity.Animal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AnimalRepository extends JpaRepository<Animal, Long> {

    @EntityGraph(attributePaths = "tutor")
    Optional<Animal> findWithTutorById(Long id);

    @EntityGraph(attributePaths = "tutor")
    List<Animal> findByTutorId(Long tutorId);

    @EntityGraph(attributePaths = "tutor")
    List<Animal> findAllByOrderByNameAsc();

    boolean existsByTutorId(Long tutorId);
}
