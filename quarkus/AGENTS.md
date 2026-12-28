# AGENTS.md

Rules for a Java backend built with Clean Architecture on Quarkus. `<svc>` is a service name (`user`), `<Svc>` its PascalCase form, and `Xxx` a feature name (`UserRegistration`).

## Stack

| Concern | Technology |
|---|---|
| Runtime | Java 21, Quarkus 3.40 (Quarkus REST + Jackson, ArC CDI, YAML config) |
| Persistence | Hibernate ORM with Panache (repository pattern); each service chooses its database when it first stores data |
| API docs | SmallRye OpenAPI + Swagger UI |
| Validation | Jakarta Bean Validation (Hibernate Validator) on requests, compact constructors in the domain |
| Ids | ULID strings from `utils/identity-generator` |
| Boilerplate | Lombok |
| Tests | JUnit 5, Mockito (BDD), AssertJ |
| Build | Maven multi-module through `./mvnw`; versions live only in the root `pom.xml` |

## Architecture

One Maven module per layer. Dependencies only point inward.

```
<svc>-service/
├── <svc>-domain/        com.ferry.<svc>.domain       value objects, aggregates, exceptions
├── <svc>-core/          com.ferry.<svc>.core         use cases and their ports
├── <svc>-gateway/       com.ferry.<svc>.gateway      adapters: entities, repositories, gateway implementations
└── <svc>-web-service/   com.ferry.<svc>.webservice   Quarkus app: controllers, presenters, exception mapping, wiring
utils/
└── identity-generator/  com.ferry.utils.generator    IdGenerator, UlidGenerator
```

| Module | May depend on | Must not contain |
|---|---|---|
| `domain` | Lombok | any framework |
| `core` | `domain`, Bean Validation | Quarkus, CDI, JPA, JAX-RS or OpenAPI types |
| `gateway` | `core`, `domain`, `utils`, Panache | JAX-RS types, business rules |
| `web-service` | everything above | business rules, queries |

A service never depends on another service's modules.

## Feature shape

Package by feature: `<aggregate>/<feature>`, e.g. `user/registration`. Every feature has the same files.

| Layer | File | Role |
|---|---|---|
| core | `XxxUseCase` | interface, `void execute(XxxRequest request, XxxPresenter presenter)` |
| core | `DefaultXxxUseCase` | the logic, a plain class |
| core | `XxxRequest`, `XxxResponse` | records; the response carries domain objects |
| core | `XxxGateway` | port for everything the use case needs from outside |
| core | `XxxPresenter` | output port, `void present(XxxResponse response)` |
| gateway | `<Implementation>XxxGateway` | implements `XxxGateway` |
| web-service | `XxxController` | the HTTP endpoint |
| web-service | `WebXxxPresenter` | implements `XxxPresenter`, builds the `RestResponse` |
| web-service | `XxxRestResponse` | the JSON body, a record |

A use case returns its result through the presenter, never as a return value.

## Naming

- An implementation is named `<Implementation><Interface>`, where the prefix says what it is built on. Never use an `Impl` suffix.

  | Port | Implementations |
  |---|---|
  | `XxxGateway` | `PanacheXxxGateway`, `RedisXxxGateway`, `HttpXxxGateway` |
  | `XxxPresenter` | `WebXxxPresenter` |
  | `IdGenerator` | `UlidGenerator` |
  | `XxxUseCase` and core collaborators, which have no technology to name | `DefaultXxxUseCase`, `Default<Name>` |

- Entity `XxxJpa`, repository `XxxPanacheRepository`, table `snake_plural`, unique constraint `uk_<table>_<column>`.
- A method that returns a boolean starts with one of: `add`, `are`, `can`, `check`, `contains`, `could`, `endsWith`, `equals`, `has`, `is`, `matches`, `must`, `put`, `remove`, `shall`, `should`, `startsWith`, `was`, `were`, `will`, `would`. Gateway and repository lookups may also use `existsBy...`. A boolean record component keeps its plain name (`active`, not `isActive`).
- An exception says what went wrong: `InvalidUsernameException`, `UsernameAlreadyTakenException`.

## Domain

- Domain types are records that validate in their compact constructor, so an invalid one cannot exist. Wrap a primitive in a value object when it has a rule.
- Create through static factories (`User.register(...)`) and unwrap through `xxxValue()` helpers (`user.usernameValue()`).
- Domain objects are immutable. Changes return a new instance through `toBuilder()`.

## Use cases

- Every use case starts with `request.validate()`. The request record implements `<Svc>Validation` and carries only presence checks (`@NotBlank`, `@NotNull`); length, format and range rules belong to the value objects.
- A use case depends only on interfaces. When a collaborator is a concrete class, split it into an interface and a `Default<Name>`.
- Signal failure by throwing a domain exception. Never return null or a status flag.

## Gateway

- Entities never leave the gateway module. Map in both directions with static `construct(...)` methods on the entity, using getters and setters, never direct field access: a lazy proxy's own fields are empty.
- Ids come from `IdGenerator.generateId()` in the gateway, never from the database.
- Every entity has the audit block: `version` (`@Version Integer`), `deleted`, `createdBy`, `createdAt`, `updatedBy`, `updatedAt`.
- Delete softly. Reads filter on `deleted is false`; uniqueness checks do not, because the database constraint counts deleted rows too.
- Write with `persistAndFlush`, so the returned object carries the database version.

## Web

- Controllers are thin: create a `WebXxxPresenter`, call `useCase.execute(request, presenter)`, return `presenter.getRestResponse()`.
- A presenter holds the state of one request, so create it in the controller method. Never make it a CDI bean.
- `@Transactional` goes on the controller method.
- Every endpoint reachable without a token lives under `/public/`, and nothing else may.
- Errors are problem details (`application/problem+json`), produced only in `<Svc>WebExceptionHandler`. A new domain exception is mapped there in the same change, otherwise it comes out as a 500.
- OpenAPI annotations stay in `web-service`: `@Tag`, `@Operation` and one `@APIResponse` per status the endpoint can return.

## Wiring

- Use cases and gateway implementations carry no CDI annotations. `<Svc>WebConfig` creates them in `@Produces @ApplicationScoped` methods that return the interface: gateway first, then use case.
- Panache repositories are the only CDI beans in `gateway`. A module outside `web-service` that holds entities or beans needs `jandex-maven-plugin`, or Quarkus does not find them.

## Configuration

- A new service has no database. Define it with the `add-persistence` skill, and never assume which one. `domain` and `core` don't know what is behind a gateway.
- Everything is in `<svc>-web-service/src/main/resources/application.yaml` with local development values. Other environments override with variables such as `QUARKUS_DATASOURCE_PASSWORD`. Never commit a real secret.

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
./mvnw install                                            # build every module and run the unit tests
./mvnw test -pl <svc>-service/<svc>-core -am              # tests of one core module
./mvnw quarkus:dev -pl <svc>-service/<svc>-web-service    # dev mode, after one install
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
| Start a project or add a service | `new-service` |
| Add a feature, end to end | `add-feature` |
| Add a use case with its domain types | `add-use-case` |
| Define the database; add or change an entity, repository or gateway | `add-persistence` |
| Add or change an endpoint, presenter or error mapping | `add-endpoint` |
| Write or change a unit test | `write-use-case-test` |
