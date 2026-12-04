# EventIF – Sistema de Gestão de Eventos Acadêmicos

Trabalho de **Tópicos em Java para a Web** (IFCE – Campus Fortaleza, Prof. Corneli Gomes Furtado Júnior).
Sistema web para divulgar eventos acadêmicos, receber inscrições em atividades, controlar presença e emitir certificados.

## Integrantes

| Nome | GitHub |
|------|--------|
| João Pedro Santos Dumont | [@jpsdumont](https://github.com/jpsdumont) |

## Vídeo explicativo

> Parte 1: https://drive.google.com/file/d/1INmgrMzhNOxyjIXSZJ6P_9gohPScGC4n/view?usp=sharing
>
> Parte 2: https://drive.google.com/file/d/1lQeDKVWHOhZ5rezXjuJVX2oDlcfz6-ug/view?usp=sharing

## Tecnologias

Java 21 · Spring Boot 3.3 · Spring MVC + Thymeleaf · Spring Data JPA/Hibernate · Spring Security 6 · PostgreSQL 16 · Bootstrap 5 (CDN) · OpenPDF · JUnit 5 + H2 (somente testes) · Maven · Docker

## Pré-requisitos

**Com Docker (recomendado):** Docker 24+ com o plugin Compose v2. Nada mais precisa estar instalado.

**Sem Docker:** JDK 21, Maven 3.9+ e PostgreSQL 14+ (qualquer versão recente).

## Como subir com Docker

```bash
git clone https://github.com/jpsdumont/eventif.git
cd eventif
docker compose up --build
```

Aguarde a mensagem `Started EventIfApplication` e acesse **http://localhost:8080**.

Se a porta 8080 estiver ocupada: `APP_PORT=8081 docker compose up --build` (e acesse `http://localhost:8081`).

Para parar: `docker compose down`. Para apagar também os dados do banco: `docker compose down -v`.

## Como subir sem Docker

1. Crie o banco e o usuário no PostgreSQL:

   ```sql
   CREATE USER eventif WITH PASSWORD 'eventif';
   CREATE DATABASE eventif OWNER eventif;
   ```

2. Execute a aplicação (os valores abaixo já são os padrões, então as variáveis são opcionais):

   ```bash
   mvn spring-boot:run
   ```

   Ou gere o jar: `mvn package -DskipTests && java -jar target/eventif-1.0.0.jar`.

3. Acesse **http://localhost:8080**. As tabelas são criadas automaticamente (`ddl-auto: update`).

## Variáveis de ambiente

| Variável | Padrão | Descrição |
|----------|--------|-----------|
| `DB_URL` | `jdbc:postgresql://localhost:5432/eventif` | URL JDBC do PostgreSQL |
| `DB_USER` | `eventif` | Usuário do banco |
| `DB_PASSWORD` | `eventif` | Senha do banco |
| `ADMIN_EMAIL` | `admin@eventif.com` | Email do administrador criado na subida |
| `ADMIN_SENHA` | `admin123` | Senha do administrador criado na subida |
| `SEED_ENABLED` | `true` | Carrega os dados de exemplo quando o banco está sem eventos |
| `PORT` | `8080` | Porta HTTP da aplicação |

## Usuários de teste

| Perfil | Email | Senha |
|--------|-------|-------|
| Administrador | `admin@eventif.com` | `admin123` |
| Organizador | `organizador@eventif.com` | `org123` |
| Participante | `participante@eventif.com` | `part123` |

Dados de exemplo (carregados na subida): 2 categorias (Tecnologia, Engenharia), 2 eventos publicados com atividades
e 1 evento encerrado (com presença do participante de teste, para demonstrar o certificado).
A atividade "Oficina de Git e GitHub" tem apenas 1 vaga, para demonstrar vagas esgotadas e lista de espera.

> Estas senhas são apenas de demonstração. Em produção, defina `ADMIN_SENHA` por variável de ambiente.

## Roteiro rápido de demonstração

1. **Visitante:** abra `/`, filtre por categoria, veja os detalhes de um evento e crie uma conta em `/cadastro`.
2. **Participante** (`participante@eventif.com`): inscreva-se em atividades, veja **Minhas inscrições**, cancele uma inscrição e emita o certificado do evento encerrado (HTML para impressão e PDF).
3. **Organizador** (`organizador@eventif.com`): crie um evento (nasce em rascunho), cadastre atividades, publique, abra **Inscritos e presença** e encerre o evento.
4. **Admin** (`admin@eventif.com`): gerencie categorias e conceda/retire o perfil de organizador em **Usuários**.
5. **Segurança:** logado como organizador, tente abrir `/organizador/eventos/{id}/editar` de um evento de outro organizador (**403**); participante acessando `/admin/**` ou `/organizador/**` também recebe 403.

## Estrutura do projeto

```
src/main/java/br/ifce/eventif
├── config/       SecurityConfig, UsuarioDetailsService, DataSeeder
├── controller/   Home, Auth, Participante, Organizador, Admin + GlobalExceptionHandler (só HTTP, sem regra de negócio)
├── service/      Regras de negócio (RN01–RN07), checagem de dono, lista de espera, certificado PDF
├── repository/   Spring Data JPA (consultas derivadas, paginadas e @Query)
├── model/        Entidades JPA e enums (Usuario, Perfil, Categoria, Evento, Atividade, Inscricao)
├── dto/          Formulários com Bean Validation e views de apresentação
└── exception/    RegraNegocioException, RecursoNaoEncontradoException
src/main/resources
├── templates/    fragments/layout + telas Thymeleaf (eventos, auth, participante, organizador, admin, error)
└── static/css/   app.css
src/test/         Testes JUnit (serviços e segurança web) com H2
```

### Onde está cada requisito

| Item | Onde |
|------|------|
| RN01–RN07 | `service/` (`UsuarioService`, `EventoService`, `AtividadeService`, `InscricaoService`) |
| RS01, RS03, RS04 | `config/SecurityConfig` |
| RS02 | `config/UsuarioDetailsService` |
| RS05 (403 ao trocar o id) | `EventoService.buscarDoOrganizador`, `AtividadeService.buscarDoOrganizador`, `InscricaoService` (lançam `AccessDeniedException`) |
| RS06 (usuário vem da sessão) | `ParticipanteController` usa `Principal`; `InscricaoService.cancelar` confere o dono |
| RS07 | `fragments/layout.html` (`sec:authorize`) e `config/DataSeeder` |
| RT02 | `EventoRepository` (`findByStatus` derivada e `findByStatus(..., Pageable)` paginada) |
| RT03 | `dto/*Form` (`@NotBlank`, `@Email`, `@Positive`, `@Size`) |
| Entidades e relacionamentos | `model/` (`@ManyToMany` Usuario–Perfil, `@OneToMany/@ManyToOne` nos demais, `UniqueConstraint` em `Inscricao`) |

## Extras implementados

- **EX01 – Lista de espera:** sem vagas, o participante pode entrar na fila; ao cancelar uma inscrição confirmada (ou ao o organizador aumentar as vagas), o primeiro da fila é promovido automaticamente.
- **EX02 – Horários sobrepostos:** não é possível se inscrever em atividades que se sobrepõem no tempo (atividades em sequência são permitidas).
- **EX03 – Certificado em PDF:** botão "Baixar PDF" na página do certificado (`/certificados/{eventoId}/pdf`).
- **EX04 – Testes automatizados:** 35 testes JUnit cobrindo RN01–RN07, EX01–EX03, 403 por troca de id e CSRF.

Não ficou nada obrigatório faltando.

## Executar os testes

```bash
mvn test
```

Os testes usam H2 em memória (perfil `test`) e não precisam de PostgreSQL.

## Decisões de projeto

- O evento só aceita edição enquanto não está encerrado; a exclusão de evento ou atividade é bloqueada se já houver inscrições.
- A inscrição usa lock pessimista na atividade para que duas inscrições simultâneas não ultrapassem o limite de vagas.
- Organizador e Admin não se inscrevem em atividades (conforme a matriz de acesso); apenas `ROLE_PARTICIPANTE`. Um usuário com os dois perfis (participante + organizador) usa ambos os menus.
