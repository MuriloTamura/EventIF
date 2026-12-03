# EventIF — Sistema de Gestão de Eventos Acadêmicos

O **EventIF** é uma aplicação web monolítica para gerenciamento completo de eventos acadêmicos no âmbito institucional (IFCE), abrangendo criação de eventos, programação de atividades, inscrições de participantes, controle de presença e emissão de certificados.

## Integrantes

- `Murilo Tamura Nobre`

## Vídeo de Demonstração

- https://youtu.be/lare1WswikM

## Tecnologias Utilizadas

- **Linguagem:** Java 21
- **Framework Web / Backend:** Spring Boot 3.4.5 (Spring MVC, Spring Data JPA, Spring Security 6, Bean Validation)
- **Frontend:** Thymeleaf + Bootstrap 5.3.3 + Bootstrap Icons
- **Banco de Dados:** PostgreSQL 16 (execução local/Docker) e H2 em memória (testes automatizados)
- **Testes:** JUnit 5 e Mockito
- **Empacotamento:** Docker e Docker Compose

## Pré-requisitos

### Para execução com Docker (recomendado)
- **Docker:** 24+ (ou Docker Desktop equivalente)
- **Docker Compose:** v2+ (`docker compose`)

### Para execução manual (sem contêiner da aplicação)
- **Java (JDK):** 21
- **Maven:** 3.9+ (ou utilizar o wrapper `./mvnw` incluso no projeto)
- **PostgreSQL:** 16

## Como Executar

### 1. Execução completa com Docker (recomendado)

Na raiz do projeto, execute:

```bash
docker compose up --build
```

O Compose inicia o PostgreSQL 16 (aguardando o `healthcheck`), constrói a imagem da aplicação com fuso horário `America/Fortaleza` e sobe o servidor Spring Boot.

Após a inicialização, acesse: `http://localhost:8080`

Para encerrar os serviços:

```bash
docker compose down
```

Para encerrar e remover também o volume do banco de dados:

```bash
docker compose down -v
```

### 2. Execução manual (sem Docker para a aplicação)

#### Passo 1: Criar o banco de dados no PostgreSQL 16

Se estiver usando o PostgreSQL 16 instalado localmente (porta padrão `5432`), crie o usuário e o banco:

```sql
CREATE USER eventif WITH PASSWORD 'eventif';
CREATE DATABASE eventif OWNER eventif;
```

*(Alternativamente, você pode subir apenas o banco via Docker na porta `5433` com `docker compose up -d db`, que já cria o banco `eventif`, usuário `eventif` e senha `eventif` automaticamente.)*

#### Passo 2: Definir as variáveis de ambiente

Para PostgreSQL local na porta `5432`:

```bash
export DB_URL="jdbc:postgresql://localhost:5432/eventif"
export DB_USER="eventif"
export DB_PASS="eventif"
```

*(Se estiver usando o banco do `docker compose up -d db`, os valores padrão de `application.properties` já apontam para `jdbc:postgresql://localhost:5433/eventif`, usuário `eventif` e senha `eventif`.)*

#### Passo 3: Executar a aplicação

```bash
./mvnw spring-boot:run
```

Ou, passando as variáveis inline:

```bash
DB_URL=jdbc:postgresql://localhost:5432/eventif DB_USER=eventif DB_PASS=eventif ./mvnw spring-boot:run
```

Acesse: `http://localhost:8080`

## Variáveis de Ambiente

| Variável | Descrição | Padrão (`application.properties`) | Valor no `docker-compose.yml` |
| :--- | :--- | :--- | :--- |
| `DB_URL` | URL JDBC de conexão com o PostgreSQL | `jdbc:postgresql://localhost:5433/eventif` | `jdbc:postgresql://db:5432/eventif` |
| `DB_USER` | Usuário do banco de dados | `eventif` | `eventif` |
| `DB_PASS` | Senha do banco de dados | `eventif` | `eventif` |
| `TZ` | Fuso horário do contêiner e da JVM | `America/Fortaleza` (via config da aplicação) | `America/Fortaleza` |
| `POSTGRES_DB` | Nome do banco criado no contêiner `db` | — | `eventif` |
| `POSTGRES_USER` | Usuário criado no contêiner `db` | — | `eventif` |
| `POSTGRES_PASSWORD` | Senha do usuário no contêiner `db` | — | `eventif` |
| `SPRING_JPA_HIBERNATE_DDL_AUTO` | Estratégia de atualização de schema do Hibernate | `update` | `update` |
| `SPRING_JPA_OPEN_IN_VIEW` | Mantém sessão JPA aberta durante renderização de views | `true` | `true` |
| `SPRING_JPA_SHOW_SQL` | Exibe consultas SQL no log | `true` (desenvolvimento) | `false` |
| `SPRING_THYMELEAF_CACHE` | Habilita cache de templates Thymeleaf | `false` (desenvolvimento) | `true` |

## Usuários de Teste (Carga Inicial)

Na primeira inicialização, o `DataInitializer` cria automaticamente os perfis, categorias, dois eventos publicados de exemplo com atividades e os seguintes usuários (todos com senha **`123456`**):

| Perfil | E-mail | Senha |
| :--- | :--- | :--- |
| Administrador (`ROLE_ADMIN`) | `admin@eventif.edu.br` | `123456` |
| Organizador (`ROLE_ORGANIZADOR`) | `organizador@eventif.edu.br` | `123456` |
| Participante (`ROLE_PARTICIPANTE`) | `participante@eventif.edu.br` | `123456` |

## Estrutura de Pacotes (`br.edu.ifce.eventif`)

- **`config`:** Configurações da aplicação, segurança HTTP/sessões (`SecurityConfig`) e carga inicial de dados (`DataInitializer`).
- **`controller`:** Controladores Spring MVC por área (público, autenticação, participante, organizador, admin) e tratamento global de exceções.
- **`dto`:** Objetos de transferência e validação de formulários com Bean Validation (`EventoDTO`, `AtividadeDTO`, `CategoriaDTO`, `CadastroUsuarioDTO`).
- **`exception`:** Exceções de domínio da aplicação (`RegraNegocioException` e `RecursoNaoEncontradoException`).
- **`model`:** Entidades JPA (`Usuario`, `Perfil`, `Categoria`, `Evento`, `Atividade`, `Inscricao`) e enums de status/tipo.
- **`repository`:** Interfaces Spring Data JPA para persistência, consultas paginadas e lock pessimista.
- **`security`:** Autenticação case-insensitive (`CustomUserDetailsService`) e invalidação de sessões ativas (`SessaoUsuarioService`).
- **`service`:** Camada de serviços transacionais que concentra todas as regras de negócio e verificações de propriedade.

## Funcionalidades e Regras de Negócio

### Funcionalidades por Perfil
- **Público:** listagem paginada de eventos publicados com filtro por categoria, visualização de detalhes/atividades, login (case-insensitive) e autocadastro de participante.
- **Participante (`/participante/**`):** inscrição em atividades, cancelamento de inscrição, acompanhamento de inscrições e emissão de certificado imprimível.
- **Organizador (`/organizador/**`):** criação/edição/exclusão de eventos, publicação (apenas em `RASCUNHO` e com ao menos 1 atividade), encerramento de eventos, CRUD de atividades, lista de inscritos e registro de presenças.
- **Administrador (`/admin/**`):** CRUD de categorias (bloqueia exclusão se vinculada a eventos) e concessão/remoção do perfil `ROLE_ORGANIZADOR` (com invalidação das sessões ativas do usuário alterado e bloqueio de autoalteração).

### Regras de Negócio e Segurança Atendidas
- **RN01:** Unicidade de e-mail (normalizado em minúsculas) no cadastro de usuários.
- **RN02:** Validação de datas/horários (término do evento não anterior ao início, atividades dentro do período do evento, término posterior ao início e revalidação das atividades existentes ao alterar datas do evento).
- **RN03:** Inscrições permitidas apenas em eventos com status `PUBLICADO`; publicação restrita a eventos em `RASCUNHO` com ao menos uma atividade; eventos `ENCERRADO` bloqueados para edição/exclusão.
- **RN04:** Impedimento de inscrição duplicada na mesma atividade.
- **RN05:** Controle de limite de vagas com lock pessimista (`PESSIMISTIC_WRITE`) para evitar concorrência e bloqueio de redução de vagas abaixo do total de inscritos.
- **RN06:** Cancelamento de inscrição permitido apenas antes do início da atividade.
- **RN07:** Emissão de certificado condicionada ao status `ENCERRADO` do evento e à presença registrada em ao menos uma atividade.
- **RS05 / RS06:** Verificação prioritária de propriedade de eventos, atividades e inscrições (retornando HTTP 403 com página dedicada), retorno HTTP 404 para recursos inexistentes e invalidação de sessão ao alterar perfis.

## Extras

- **EX02 — Implementado:** Detecção de choque de horário entre atividades inscritas pelo mesmo participante (`InscricaoService`).
- **EX04 — Implementado:** Suíte de testes automatizados das regras de negócio e segurança (JUnit 5 + Mockito + H2) e empacotamento completo via Docker/Docker Compose.
- **EX01 (Lista de espera) — NÃO implementado.**
- **EX03 (Certificado em PDF gerado no servidor) — NÃO implementado** *(o sistema disponibiliza certificado em HTML estilizado para impressão/salvar como PDF pelo navegador).*

## Como Rodar os Testes

Os testes utilizam H2 em memória (`src/test/resources/application.properties`) e mocks com Mockito, não exigindo PostgreSQL ativo. Para executar toda a suíte:

```bash
./mvnw test
```
