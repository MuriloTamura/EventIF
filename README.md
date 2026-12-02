# EventIF — Sistema de Gestão de Eventos Acadêmicos

O **EventIF** é uma aplicação web monolítica para gerenciamento completo de eventos acadêmicos no âmbito institucional (IFCE), abrangendo criação de eventos, programação de atividades, inscrições de participantes, controle de presença e emissão de certificados.

## Tecnologias Utilizadas

- **Linguagem:** Java 21
- **Framework Web / Backend:** Spring Boot 3.4.5 (Spring MVC, Spring Data JPA, Spring Security 6, Bean Validation)
- **Frontend:** Thymeleaf + Bootstrap 5.3.3 + Bootstrap Icons
- **Banco de Dados:** PostgreSQL 16 (produção/Docker) e H2 (testes automatizados)
- **Testes:** JUnit 5 e Mockito
- **Empacotamento:** Docker e Docker Compose

## Como Executar

### 1. Execução completa via Docker (recomendado)

Suba o banco de dados PostgreSQL e a aplicação Spring Boot em contêineres:

```bash
docker compose up --build
```

Após a inicialização, acesse: `http://localhost:8080`

Para encerrar os serviços:

```bash
docker compose down
```

### 2. Execução local em desenvolvimento

Suba apenas o serviço de banco de dados via Docker:

```bash
docker compose up -d db
```

Em seguida, execute a aplicação apontando para a porta `5433` e a senha `eventif` configuradas no `docker-compose.yml`:

```bash
DB_URL=jdbc:postgresql://localhost:5433/eventif DB_PASS=eventif ./mvnw spring-boot:run
```

## Credenciais de Acesso (Carga Inicial)

Na primeira inicialização, o `DataInitializer` cria automaticamente os perfis, categorias, eventos publicados de exemplo e os seguintes usuários (todos com senha **`123456`**):

| Perfil | E-mail | Senha |
| :--- | :--- | :--- |
| Administrador (`ROLE_ADMIN`) | `admin@eventif.edu.br` | `123456` |
| Organizador (`ROLE_ORGANIZADOR`) | `organizador@eventif.edu.br` | `123456` |
| Participante (`ROLE_PARTICIPANTE`) | `participante@eventif.edu.br` | `123456` |

## Funcionalidades e Regras de Negócio

### Funcionalidades por Perfil
- **Público:** listagem paginada de eventos publicados com filtro por categoria, visualização de detalhes/atividades, login e autocadastro de participante.
- **Participante (`/participante/**`):** inscrição em atividades, cancelamento de inscrição, acompanhamento de inscrições e emissão de certificado imprimível.
- **Organizador (`/organizador/**`):** criação/edição/exclusão de eventos, publicação (exige ao menos 1 atividade) e encerramento de eventos, CRUD de atividades, lista de inscritos e registro de presenças.
- **Administrador (`/admin/**`):** CRUD de categorias (com bloqueio de exclusão se vinculada a eventos) e concessão/remoção do perfil `ROLE_ORGANIZADOR` para usuários.

### Regras de Negócio Atendidas
- **RN01:** Unicidade de e-mail no cadastro de usuários.
- **RN02:** Validação de datas/horários (término do evento não anterior ao início; atividades dentro do período do evento e com término posterior ao início).
- **RN03:** Inscrições permitidas apenas em eventos com status `PUBLICADO`.
- **RN04:** Impedimento de inscrição duplicada na mesma atividade.
- **RN05:** Controle de limite de vagas disponíveis (inclusive na redução de vagas pelo organizador).
- **RN06:** Cancelamento de inscrição permitido apenas antes do início da atividade.
- **RN07:** Emissão de certificado condicionada ao status `ENCERRADO` do evento e à presença registrada em ao menos uma atividade.
- **EX02:** Detecção de choque de horário entre atividades inscritas pelo mesmo participante.
- **RS05 / RS06:** Verificação de propriedade de eventos, atividades e inscrições, retornando HTTP 403 em acessos indevidos.

## Testes Automatizados

Os testes utilizam H2 em memória (`src/test/resources/application.properties`) e mocks com Mockito, não exigindo PostgreSQL ativo. Para executar toda a suíte:

```bash
./mvnw test
```
