package com.petshop.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.petshop.domain.entity.Employee;
import com.petshop.domain.enums.EmployeeRole;
import com.petshop.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class PetshopApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createUsers() {
        createUserIfAbsent("admin", "admin-test-password", EmployeeRole.ADMIN, "ADMIN");
        createUserIfAbsent("funcionario", "employee-test-password", EmployeeRole.EMPLOYEE, "BANHO");
    }

    @Test
    void publicCatalogIsAvailableButEmployeeDataRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/public/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").exists());

        mockMvc.perform(get("/api/employee/tutors"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/employees")
                        .with(httpBasic("funcionario", "employee-test-password")))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/employee/auth/me")
                        .with(httpBasic("admin", "admin-test-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    void completeFrontDeskFlowFromTutorToPayment() throws Exception {
        MvcResult tutorResult = mockMvc.perform(post("/api/employee/tutors")
                        .with(httpBasic("admin", "admin-test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Maria Silva",
                                  "cpf": "529.982.247-25",
                                  "phone": "(81) 99999-8888",
                                  "email": "MARIA@example.com"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.cpf").value("52998224725"))
                .andExpect(jsonPath("$.email").value("maria@example.com"))
                .andReturn();
        long tutorId = readId(tutorResult);

        mockMvc.perform(post("/api/employee/tutors")
                        .with(httpBasic("admin", "admin-test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Outra Maria",
                                  "cpf": "52998224725",
                                  "phone": "81988887777",
                                  "email": "outra@example.com"
                                }
                                """))
                .andExpect(status().isConflict());

        MvcResult animalResult = mockMvc.perform(post("/api/employee/animals")
                        .with(httpBasic("admin", "admin-test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Rex",
                                  "species": "DOG",
                                  "breed": "Vira-lata",
                                  "age": 4,
                                  "weight": 12.5,
                                  "tutorId": %d
                                }
                                """.formatted(tutorId)))
                .andExpect(status().isCreated())
                .andReturn();
        long animalId = readId(animalResult);

        String scheduledAt = LocalDateTime.now().plusDays(2)
                .withHour(9).withMinute(0).withSecond(0).withNano(0)
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        MvcResult appointmentResult = mockMvc.perform(post("/api/employee/appointments")
                        .with(httpBasic("admin", "admin-test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "animalId": %d,
                                  "tutorId": %d,
                                  "scheduledDateTime": "%s",
                                  "serviceType": "BATH",
                                  "notes": "Shampoo neutro"
                                }
                                """.formatted(animalId, tutorId, scheduledAt)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andExpect(jsonPath("$.department").value("BANHO"))
                .andReturn();
        long appointmentId = readId(appointmentResult);

        mockMvc.perform(put("/api/employee/appointments/{id}/start", appointmentId)
                        .with(httpBasic("admin", "admin-test-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(put("/api/employee/appointments/{id}/complete", appointmentId)
                        .with(httpBasic("admin", "admin-test-password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        mockMvc.perform(post("/api/employee/payments")
                        .with(httpBasic("admin", "admin-test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "appointmentId": %d,
                                  "paymentMethod": "PIX",
                                  "discount": 5.00
                                }
                                """.formatted(appointmentId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountPaid").value(40.00))
                .andExpect(jsonPath("$.employeeUsername").value("admin"));

        mockMvc.perform(post("/api/employee/payments")
                        .with(httpBasic("admin", "admin-test-password"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "appointmentId": %d,
                                  "paymentMethod": "PIX",
                                  "discount": 0
                                }
                                """.formatted(appointmentId)))
                .andExpect(status().isConflict());
    }

    private void createUserIfAbsent(String username, String password, EmployeeRole role, String department) {
        if (employeeRepository.existsByUsername(username)) {
            return;
        }
        employeeRepository.save(Employee.builder()
                .username(username)
                .email(username + "@example.com")
                .password(passwordEncoder.encode(password))
                .fullName(username)
                .department(department)
                .role(role)
                .enabled(true)
                .accountNonLocked(true)
                .credentialsNonExpired(true)
                .accountNonExpired(true)
                .build());
    }

    private long readId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
