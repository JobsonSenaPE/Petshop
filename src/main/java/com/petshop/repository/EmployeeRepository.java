package com.petshop.repository;

import com.petshop.domain.entity.Employee;
import com.petshop.domain.enums.EmployeeRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {
    Optional<Employee> findByUsername(String username);
    Optional<Employee> findByEmail(String email);
    List<Employee> findByDepartment(String department);
    List<Employee> findAllByOrderByFullNameAsc();
    boolean existsByUsername(String username);
    boolean existsByEmail(String email);
    long countByRoleAndEnabledTrue(EmployeeRole role);
}
