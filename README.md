# Petshop — Sistema de Gestão

[![CI](https://github.com/JobsonSenaPE/Petshop/actions/workflows/ci.yml/badge.svg)](https://github.com/JobsonSenaPE/Petshop/actions/workflows/ci.yml)

Aplicação web para a equipe de um pequeno pet shop gerenciar tutores, animais, agenda de serviços e pagamentos. O sistema roda em um único serviço Spring Boot, com interface no navegador, API REST documentada e banco PostgreSQL persistente via Docker Compose.

## O que já funciona

- Login da equipe com perfis **Administrador** e **Funcionário** (HTTP Basic + BCrypt).
- Cadastro e consulta de tutores, com normalização e validação de CPF, telefone e email.
- Cadastro e consulta de animais vinculados ao tutor.
- Catálogo de serviços: banho, tosa, consulta veterinária e combos, com preço e departamento.
- Agendamento em blocos de 2 horas, das 8h às 20h, com pausa das 12h às 13h e proteção contra conflito do mesmo animal.
- Agenda por data e departamento: confirmar, iniciar, concluir e cancelar atendimentos.
- Cancelamento com taxa de 50% quando feito a menos de 2 horas do horário marcado.
- Pagamento calculado pelo servidor a partir do preço do serviço, com desconto validado e proteção contra pagamento duplicado.
- Histórico de pagamentos e total gasto por tutor.
- Administração de funcionários: criar, ativar/desativar e redefinir senha.
- Interface web responsiva servida pela própria aplicação.
- Swagger/OpenAPI, health check do Actuator, migrações Flyway e testes unitários + integração.

## Como usar com Docker (recomendado)

Pré-requisito: Docker com Compose.

```bash
git clone https://github.com/JobsonSenaPE/Petshop.git
cd Petshop
cp .env.example .env
```

Edite o `.env` e troque **todas** as senhas de exemplo. Depois:

```bash
docker compose up --build -d
docker compose ps
```

Abra:

- Interface: <http://localhost:8080>
- Swagger: <http://localhost:8080/swagger-ui.html>
- Health check: <http://localhost:8080/actuator/health>

O primeiro administrador é criado a partir de `PETSHOP_ADMIN_USERNAME` e `PETSHOP_ADMIN_PASSWORD` do `.env`. Não existe senha padrão no código. Depois do primeiro acesso, crie os demais funcionários pela aba **Funcionários**.

Para parar sem apagar os dados:

```bash
docker compose down
```

Os dados ficam no volume `petshop-db`. Só use `docker compose down -v` se quiser apagar o banco local de propósito.

## Como rodar para desenvolvimento

Pré-requisito: JDK 17. O projeto inclui Maven Wrapper; no Linux/macOS, se o arquivo perder a permissão de execução ao ser baixado, rode `chmod +x mvnw` uma vez.

```bash
export PETSHOP_ADMIN_PASSWORD='defina-uma-senha-local'
./mvnw spring-boot:run
```

O perfil padrão `dev` usa H2 em arquivo (`./data/petshopdb`), então os dados locais permanecem entre reinícios. A interface fica em <http://localhost:8080>.

Dados fictícios de demonstração são opcionais e só são criados se você pedir explicitamente:

```bash
PETSHOP_SEED_SAMPLE_DATA=true ./mvnw spring-boot:run
```

## Testes

```bash
./mvnw test
```

A suíte cobre regras de disponibilidade, agendamento/cancelamento, cadastro de tutor, pagamento e um fluxo de integração da API com autenticação, cadastro, agendamento, atendimento e pagamento. A CI do GitHub Actions executa os testes a cada push e pull request para `master`.

## Arquitetura

```text
src/main/java/com/petshop
├── config       # segurança, OpenAPI e administrador inicial via ambiente
├── controller   # API pública (catálogo), área do funcionário e administração
├── domain
│   ├── dto      # entrada/saída da API
│   ├── entity   # entidades JPA
│   └── enum     # serviços, status, espécies, pagamento e perfis
├── exception    # erros de domínio e tratamento global
├── repository   # Spring Data JPA
└── service      # regras de negócio

src/main/resources
├── db/migration # schema versionado com Flyway
└── static       # interface web (HTML, CSS e JavaScript)
```

Principais tecnologias: Java 17, Spring Boot 3.5, Spring Web, Spring Data JPA, Spring Security, Bean Validation, Flyway, PostgreSQL, H2 (desenvolvimento/testes), springdoc-openapi, JUnit 5 e Mockito.

## Segurança e privacidade

- Apenas o catálogo de serviços e a consulta genérica de horários são públicos.
- Tutores, animais, agenda, pagamentos e histórico exigem login da equipe.
- Atualização/exclusão de cadastros e gestão de funcionários exigem perfil administrador.
- Senhas são armazenadas com BCrypt; nenhuma credencial de exemplo é criada automaticamente.
- O valor do pagamento é calculado no servidor; o cliente informa apenas forma de pagamento e desconto.
- Cadastros com histórico de agendamentos não podem ser excluídos, preservando o registro operacional.
- Em produção, sirva a aplicação atrás de HTTPS e mantenha o `.env` fora do Git.

## Principais endpoints

### Públicos

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/public/services` | Serviços, preços e departamentos |
| `GET` | `/api/public/available-slots?from=...&to=...` | Horários possíveis no período |

### Equipe autenticada

| Método | Endpoint | Descrição |
|---|---|---|
| `GET` | `/api/employee/auth/me` | Usuário autenticado |
| `POST` / `GET` | `/api/employee/tutors` | Cadastrar e listar tutores |
| `POST` / `GET` | `/api/employee/animals` | Cadastrar e listar animais |
| `POST` | `/api/employee/appointments` | Agendar atendimento |
| `GET` | `/api/employee/appointments/date/{data}` | Agenda do dia |
| `PUT` | `/api/employee/appointments/{id}/confirm` | Confirmar |
| `PUT` | `/api/employee/appointments/{id}/start` | Iniciar |
| `PUT` | `/api/employee/appointments/{id}/complete` | Concluir |
| `POST` | `/api/employee/appointments/{id}/cancel` | Cancelar |
| `POST` | `/api/employee/payments` | Registrar pagamento |
| `GET` | `/api/employee/payments/tutor/{id}/history` | Histórico do tutor |

### Administrador

| Método | Endpoint | Descrição |
|---|---|---|
| `PUT` / `DELETE` | `/api/admin/tutors/{id}` | Atualizar/excluir tutor sem histórico |
| `PUT` / `DELETE` | `/api/admin/animals/{id}` | Atualizar/excluir animal sem histórico |
| `GET` / `POST` | `/api/admin/employees` | Listar/criar funcionários |
| `PUT` | `/api/admin/employees/{id}` | Atualizar funcionário |
| `PUT` | `/api/admin/employees/{id}/password` | Redefinir senha |

A documentação completa e interativa fica no Swagger da aplicação.

## Configuração

| Variável | Uso |
|---|---|
| `POSTGRES_PASSWORD` | Senha do PostgreSQL no Compose |
| `PETSHOP_ADMIN_USERNAME` | Usuário do administrador inicial |
| `PETSHOP_ADMIN_PASSWORD` | Senha do administrador inicial |
| `PETSHOP_ADMIN_EMAIL` | Email do administrador inicial |
| `PETSHOP_SEED_SAMPLE_DATA` | `true` apenas para demonstração com dados fictícios |
| `PETSHOP_API_DOCS_ENABLED` | Liga/desliga Swagger em produção |
| `PETSHOP_CORS_ALLOWED_ORIGINS` | Origens permitidas, separadas por vírgula, se houver frontend externo |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexão PostgreSQL fora do Compose |

## Limitações atuais

- É um sistema interno da equipe; ainda não há conta de cliente nem agendamento self-service com login do tutor.
- A agenda controla conflito por animal e bloco de horário, mas ainda não modela capacidade simultânea por funcionário/departamento.
- Pagamento é registro operacional (dinheiro, PIX ou cartão), sem integração com gateway de cobrança.
- Não há lembretes automáticos por WhatsApp/email.

## Autor

Desenvolvido por [Jobson Sena](https://github.com/JobsonSenaPE), profissional em transição para tecnologia, com foco em desenvolvimento Java.
