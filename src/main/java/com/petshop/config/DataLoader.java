package com.petshop.config;

import com.petshop.domain.entity.Animal;
import com.petshop.domain.entity.Employee;
import com.petshop.domain.entity.Tutor;
import com.petshop.domain.enums.EmployeeRole;
import com.petshop.domain.enums.Species;
import com.petshop.repository.AnimalRepository;
import com.petshop.repository.EmployeeRepository;
import com.petshop.repository.TutorRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Creates the first administrator only from environment-provided configuration.
 * No default password or sample employee is created.
 */
@Component
@RequiredArgsConstructor
public class DataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final EmployeeRepository employeeRepository;
    private final TutorRepository tutorRepository;
    private final AnimalRepository animalRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${petshop.bootstrap.admin-username:admin}")
    private String adminUsername;

    @Value("${petshop.bootstrap.admin-email:admin@petshop.local}")
    private String adminEmail;

    @Value("${petshop.bootstrap.admin-password:}")
    private String adminPassword;

    @Value("${petshop.bootstrap.admin-full-name:Administrador}")
    private String adminFullName;

    @Value("${petshop.seed.sample-data:false}")
    private boolean seedSampleData;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createBootstrapAdminIfConfigured();
        if (seedSampleData && tutorRepository.count() == 0) {
            createSampleTutorsAndAnimals();
        }
    }

    private void createBootstrapAdminIfConfigured() {
        String username = adminUsername == null ? "admin" : adminUsername.trim().toLowerCase(Locale.ROOT);
        if (employeeRepository.existsByUsername(username)) {
            return;
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            if (employeeRepository.count() == 0) {
                log.warn("Nenhum funcionário cadastrado. Defina PETSHOP_ADMIN_PASSWORD e reinicie para criar o administrador inicial.");
            }
            return;
        }
        if (adminPassword.length() < 8) {
            throw new IllegalStateException("PETSHOP_ADMIN_PASSWORD deve ter pelo menos 8 caracteres.");
        }
        Employee admin = Employee.builder()
                .username(username)
                .email(adminEmail.trim().toLowerCase(Locale.ROOT))
                .password(passwordEncoder.encode(adminPassword))
                .fullName(adminFullName.trim())
                .department("ADMIN")
                .role(EmployeeRole.ADMIN)
                .enabled(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .accountNonExpired(true)
                .build();
        employeeRepository.save(admin);
        log.info("Administrador inicial '{}' criado a partir da configuração de ambiente.", username);
    }

    private void createSampleTutorsAndAnimals() {
        Tutor tutor1 = tutorRepository.save(Tutor.builder()
                .name("Ana Silva")
                .cpf("52998224725")
                .phone("81999999999")
                .email("ana@example.com")
                .build());
        Tutor tutor2 = tutorRepository.save(Tutor.builder()
                .name("Bruno Costa")
                .cpf("11144477735")
                .phone("81988888888")
                .email("bruno@example.com")
                .build());

        animalRepository.save(Animal.builder()
                .name("Rex")
                .species(Species.DOG)
                .breed("Vira-lata")
                .age(4)
                .weight(12.5)
                .tutor(tutor1)
                .build());
        animalRepository.save(Animal.builder()
                .name("Mimi")
                .species(Species.CAT)
                .breed("Siamês")
                .age(2)
                .weight(4.2)
                .tutor(tutor2)
                .build());
        log.info("Dados de exemplo criados porque PETSHOP_SEED_SAMPLE_DATA=true.");
    }
}
