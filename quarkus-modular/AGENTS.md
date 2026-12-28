# AGENTS.md

Rules for a Java backend built with Clean Architecture on Quarkus, in one Maven module. `<app>` is the package of the application (`shop`), `Xxx` a feature name (`RegisterUser`), `<Aggregate>` what it works on (`User`).

## Stack

| Concern | Technology |
|---|---|
| Runtime | Java 21, Quarkus 3.40 (Quarkus REST + Jackson, ArC CDI, YAML config) |
| Persistence | Hibernate ORM with Panache (repository pattern), schema managed by Flyway; the project chooses its database when it first stores data |
| API docs | SmallRye OpenAPI + Swagger UI |
| Ids | ULID strings from the `IdGenerator` port |
| Boilerplate | Lombok, except in `domain` |
| Tests | JUnit 5, Mockito (BDD), AssertJ, ArchUnit for the layer rules |
| Build | Maven, one module, through `./mvnw` |

## Architecture

One Maven module, one package per layer. Dependencies only point inward.

```
src/main/java/com/ferry/<app>/
├── domain/    records with their rules, shared exceptions
├── core/      use cases, their ports and logic-only collaborators
├── gateway/   adapters to the outside: entities, repositories, gateway implementations
└── web/       controllers, presenters, exception mapping, wiring, tool implementations
```

| Layer | May depend on | Must not contain |
|---|---|---|
| `domain` | the JDK | any library, Lombok included |
| `core` | the JDK, Lombok, `domain` | Quarkus, CDI, JPA, JAX-RS or any other library |
| `gateway` | `core`, `domain`, any library | HTTP endpoints, business rules |
| `web` | everything above | business rules, queries |

The compiler doesn't check this, because all layers share one module. `ModularityTest` does, on every `./mvnw test`. When it fails, move the code to the right layer or put a port in between. Never loosen a rule to make it pass. It reads bytecode, so it can't see Lombok annotations in `domain`; keep those out yourself.

Every class lives in one of the four layers. Don't add a fifth top-level package.

## Feature shape

Inside a layer, package by aggregate. Inside `core`, each feature gets its own package: `core/user/register`.

| Location | File | Role |
|---|---|---|
| `core/<aggregate>/<feature>` | `XxxUseCase` | interface, `void execute(XxxRequest request, XxxPresenter presenter)` |
| | `DefaultXxxUseCase` | the logic, a plain class |
| | `XxxRequest` | record with the raw input |
| | `XxxPresenter` | output port, `void present(... response)` |
| | `XxxResponse` | record with the result, unless a shared view fits |
| `core/<aggregate>` | `<Aggregate>Gateway` | storage port, shared by the features of the aggregate |
| | `<Aggregate>View` | result record shared by several features |
| `gateway/<aggregate>` | `<Technology><Aggregate>Gateway` | implements the port |
| `web/<aggregate>` | `<Aggregate>Controller` | the HTTP endpoints of the aggregate |

A use case returns its result through the presenter, never as a return value.

## Naming

- An implementation is named `<Implementation><Interface>`, where the prefix says what it is built on. Never use an `Impl` suffix.

  | Port | Implementations |
  |---|---|
  | `<Aggregate>Gateway` | `PanacheUserGateway`, `InMemoryUserGateway`, `HttpUserGateway` |
  | tool ports in `core/tools` | `UlidIdGenerator`, `RedisCacheHandler` |
  | `XxxPresenter` | `WebXxxPresenter`, only when `ResponseHolder` isn't enough |
  | `XxxUseCase` and core collaborators, which have no technology to name | `DefaultXxxUseCase`, `Default<Name>` |

- Entity `XxxJpa`, repository `XxxPanacheRepository`, table `snake_plural`, unique constraint `uk_<table>_<column>`, index `ix_<table>_<column>`.
- A method that returns a boolean starts with one of: `add`, `are`, `can`, `check`, `contains`, `could`, `endsWith`, `equals`, `has`, `is`, `matches`, `must`, `put`, `remove`, `shall`, `should`, `startsWith`, `was`, `were`, `will`, `would`. So `isUsernameTaken`, not `existsByUsername`. A boolean record component keeps its plain name (`active`, not `isActive`).

## Domain

- A value with a rule gets a value object: a record that normalizes and validates in its compact constructor (`Username`, `BirthDate`).
- An aggregate is a record created through a static factory that takes value objects and stores their plain values: `User.register(id, username, birthDate, now)`. Rows read back skip the rules, so tightening a rule never makes old data unreadable.
- Domain objects are immutable. A change is a method that returns a new instance.
- Failures use the shared exceptions in `domain/common/exception`. Add a new one only for a status they don't cover.

  | Exception | Status |
  |---|---|
  | `InvalidInputException` | 400 |
  | `UnauthorizedException` | 401 |
  | `ForbiddenException` | 403 |
  | `NotFoundException` | 404 |
  | `ConflictException` | 409 |

## Use cases

- A use case depends only on interfaces: gateways, tool ports and collaborators.
- It rejects a null request, then builds the value objects, then checks the rules that need a gateway, and only then changes state.
- Ids come from `IdGenerator`, called by the use case. The database never generates them.
- Signal failure by throwing a domain exception. Never return null or a status flag.
- Logic shared by several use cases becomes a collaborator in `core/<aggregate>`: an interface plus a `Default<Name>`.
- A technical need (hashing, tokens, cache, events) becomes a port in `core/tools`. Its implementation goes in `gateway` when it talks to another system, otherwise in `web/tools`.

## Gateway

- Entities never leave `gateway/<aggregate>`. The gateway maps them to domain records.
- Entities have `version`, `created_at` and `updated_at`.
- Every schema change is a new Flyway migration. Never edit one that has been applied; Hibernate only validates.

## Web

- Controllers are thin: build the request, call the use case, return what was presented. `ResponseHolder` captures the result: `useCase.execute(request, holder::set)`.
- Endpoints are resources under `/api`: `POST /api/users`, `GET /api/users/{username}`.
- `@Transactional` goes on every controller method that writes, and nowhere else.
- Errors are problem details (`application/problem+json`), produced only in `WebExceptionHandler`.
- The skeleton has no authentication. Once there is some, the controller passes the caller's id into the request record; `core` never reads a token or a security context itself.

## Wiring

- Use cases and collaborators carry no CDI annotations. `UseCaseConfig` creates them in `@Produces @ApplicationScoped` methods that return the interface.
- `ToolConfig` does the same for tool ports.
- Panache gateways and repositories are `@ApplicationScoped` beans and need no producer.

## Configuration

- A new project has no database. Define it with the `add-persistence` skill, and never assume which one.
- Everything is in `src/main/resources/application.yaml` with local development values. Other environments override with variables such as `QUARKUS_DATASOURCE_PASSWORD`. Never commit a real secret.

## Tests

- Every use case, and every collaborator with its own logic, ships with a unit test in the same change.
- One test class covers one class. It is the only real object; every dependency is a mock.
- Follow the `write-use-case-test` skill for the exact style.

## Code style

- No explanatory comments or Javadoc in code. Documentation goes in `README.md` or this file.
- Tabs. No space before a brace or parenthesis: `class Foo{`, `if(ready){`, `void run(){`.
- Constructor injection through `@RequiredArgsConstructor` and `private final` fields.
- Every Java and POM file has exactly one banner, with the month it was created. In Java it sits between the imports and the type; in a POM, right after the XML declaration. IntelliJ adds it to files created in the IDE, so write it only for files created elsewhere.

  ```java
  /************************
   * Made by [MR Ferry™]  *
   * on November 2026     *
   ************************/
  ```

  ```xml
  <!--~~~~~~~~~~~~~~~~~~~~~
    ~ Made by [MR Ferry™] ~
    ~ on November 2026    ~
    ~~~~~~~~~~~~~~~~~~~~~-->
  ```

## Commands

```bash
./mvnw test                         # unit tests and layer rules
./mvnw test -Dtest=ModularityTest   # layer rules only
./mvnw package                      # tests, then target/quarkus-app/quarkus-run.jar
./mvnw quarkus:dev                  # dev mode
```

In dev mode, Swagger UI is at `/q/swagger-ui` and the spec at `/q/openapi`.

## Working in this repository

- Run builds, tests and dev servers only when asked. Otherwise name the command that verifies the change.
- When behaviour, configuration or an endpoint changes, update `README.md` in the same change.
- Commit messages are one line, `<type>: <title>`, with no scope, body or footer: `feat: add user registration`.

## Skills

They live in `.claude/skills/`. Read the matching `SKILL.md` before starting.

| Task | Skill |
|---|---|
| Start a project | `new-project` |
| Add a feature, end to end | `add-feature` |
| Add a use case, collaborator or tool port, with its domain types | `add-use-case` |
| Define the database; add or change a migration, entity, repository or gateway | `add-persistence` |
| Add or change an endpoint, presenter or error mapping | `add-endpoint` |
| Write or change a unit test | `write-use-case-test` |
