# Petshop API

API REST para gestão de pequenos pet shops, desenvolvida em Java com Spring Boot. O sistema organiza o fluxo principal de atendimento: cadastro de tutores e animais, agendamento de serviços, controle da agenda por departamento, registro de pagamentos e histórico de gastos do tutor.

> Projeto de portfólio em evolução, criado para praticar desenvolvimento backend com Java, Spring, persistência relacional, regras de negócio e segurança.

## Funcionalidades

- Cadastro e consulta de tutores, com validação de CPF e e-mail únicos.
- Cadastro e consulta de animais vinculados a um tutor.
- Catálogo de serviços com preços e departamentos:
  - banho;
  - tosa;
  - atendimento veterinário;
  - combinações de banho, tosa e veterinário.
- Agendamento de serviços para um animal, com validação de vínculo entre animal e tutor.
- Consulta de horários disponíveis.
- Regras de disponibilidade:
  - atendimento das 8h às 20h;
  - pausa para almoço das 12h às 13h;
  - intervalos de 2 horas para evitar conflitos do mesmo animal.
- Cancelamento de agendamento, com regra de taxa para cancelamentos próximos ao horário marcado.
- Área do funcionário para consultar tutores, animais e agenda por departamento e data.
- Início e conclusão de atendimentos pelo funcionário.
- Registro de pagamento com desconto ou taxa de cancelamento, quando aplicável.
- Histórico de atendimentos/pagamentos e total gasto por tutor.
- Tratamento centralizado de erros com exceções próprias do domínio.

## Tecnologias

- Java 17
- Spring Boot 3.2
- Spring Web
- Spring Data JPA
- Spring Security
- Bean Validation
- H2 Database (ambiente de desenvolvimento)
- Maven
- Lombok

## Arquitetura

O projeto segue uma organização em camadas:

```text
src/main/java/com/petshop
├── config       # segurança e carga inicial de dados de desenvolvimento
├── controller   # endpoints REST públicos e da área do funcionário
├── domain
│   ├── dto      # objetos de entrada e saída da API
│   ├── entity   # entidades JPA
│   └── enum     # tipos de serviço, status, espécies e formas de pagamento
├── exception    # exceções de domínio e tratamento global de erros
├── repository   # acesso a dados com Spring Data JPA
└── service      # regras de negócio
```

As principais entidades são `Tutor`, `Animal`, `Appointment`, `ServiceRecord` e `Employee`.

## Como executar

### Pré-requisitos

- JDK 17
- Maven

### Executando a aplicação

```bash
git clone https://github.com/JobsonSenaPE/Petshop.git
cd Petshop
mvn spring-boot:run
```

A API sobe, por padrão, em:

```text
http://localhost:8080/api
```

Também é possível gerar o pacote e executar o arquivo JAR:

```bash
mvn clean package
java -jar target/petshop-system-1.0.0.jar
```

## Banco de dados

Em desenvolvimento, a aplicação usa H2 em memória. Os dados são recriados a cada inicialização e não permanecem após o encerramento da aplicação.

O console do H2 fica disponível em ambiente local para inspeção durante o desenvolvimento. Essa configuração não deve ser usada em produção.

## Segurança

Os endpoints públicos ficam em `/api/public/**`. Os endpoints da área do funcionário ficam em `/api/employee/**` e exigem autenticação HTTP Basic com o perfil `EMPLOYEE`.

As senhas são armazenadas com BCrypt. Para desenvolvimento, a aplicação carrega funcionários e dados de exemplo automaticamente; essas credenciais de exemplo não devem ser utilizadas fora do ambiente local.

## Principais endpoints

### Área pública

| Método | Endpoint | Descrição |
|---|---|---|
| `POST` | `/api/public/tutors/register` | Cadastra um tutor |
| `GET` | `/api/public/tutors/{id}` | Consulta um tutor |
| `GET` | `/api/public/tutors/search/cpf/{cpf}` | Busca um tutor pelo CPF |
| `POST` | `/api/public/animals` | Cadastra um animal |
| `GET` | `/api/public/animals/{id}` | Consulta um animal |
| `GET` | `/api/public/animals/tutor/{tutorId}` | Lista os animais de um tutor |
| `GET` | `/api/public/appointments/services` | Lista serviços e preços |
| `POST` | `/api/public/appointments/schedule` | Agenda um serviço |
| `GET` | `/api/public/appointments/{appointmentId}` | Consulta um agendamento |
| `GET` | `/api/public/appointments/tutor/{tutorId}` | Lista agendamentos de um tutor |
| `POST` | `/api/public/appointments/{appointmentId}/cancel` | Cancela um agendamento |
| `GET` | `/api/public/appointments/available-slots?from={inicio}&to={fim}` | Consulta horários disponíveis |
| `POST` | `/api/public/payments/process` | Registra um pagamento |
| `GET` | `/api/public/payments/tutor/{tutorId}/total-spent` | Consulta o total gasto por um tutor |
| `GET` | `/api/public/payments/tutor/{tutorId}/history` | Consulta o histórico de um tutor |

Exemplo rápido para listar os serviços:

```bash
curl http://localhost:8080/api/public/appointments/services
```

### Área do funcionário

Estes endpoints exigem autenticação:

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/employee/admin/tutors` | Lista tutores |
| `GET` | `/api/employee/admin/tutors/{id}` | Consulta um tutor |
| `PUT` | `/api/employee/admin/tutors/{id}` | Atualiza um tutor |
| `DELETE` | `/api/employee/admin/tutors/{id}` | Remove um tutor |
| `GET` | `/api/employee/admin/animals` | Lista animais |
| `GET` | `/api/employee/admin/animals/{id}` | Consulta um animal |
| `PUT` | `/api/employee/admin/animals/{id}` | Atualiza um animal |
| `DELETE` | `/api/employee/admin/animals/{id}` | Remove um animal |
| `GET` | `/api/employee/admin/tutors/{tutorId}/animals` | Lista animais de um tutor |
| `GET` | `/api/employee/appointments/today/department/{department}` | Agenda do dia por departamento |
| `GET` | `/api/employee/appointments/date/{date}/department/{department}` | Agenda de uma data por departamento |
| `GET` | `/api/employee/appointments/departments` | Lista departamentos |
| `PUT` | `/api/employee/appointments/{appointmentId}/start` | Inicia um atendimento |
| `PUT` | `/api/employee/appointments/{appointmentId}/complete` | Conclui um atendimento |

Uma coleção do Postman está disponível em `src/Petshop.postman_collection.json`.

## Status e próximos passos

O projeto está funcional como estudo de backend, mas ainda não está pronto para produção. Os próximos passos planejados são:

- adicionar testes automatizados com JUnit e Mockito;
- migrar o banco de desenvolvimento para PostgreSQL com Docker Compose;
- documentar a API com Swagger/OpenAPI;
- adicionar integração contínua com GitHub Actions;
- revisar a configuração de segurança para um ambiente de produção;
- publicar uma demonstração acessível.

## Autor

Desenvolvido por [Jobson Sena](https://github.com/JobsonSenaPE), profissional em transição para a área de tecnologia, com foco em desenvolvimento Java.
