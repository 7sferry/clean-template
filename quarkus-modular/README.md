# Quarkus modular template

Rules and skills that let a coding agent build a Java backend with Clean Architecture on Quarkus, as **one Maven module**. It also has a script that creates the project skeleton, which works without an agent.

The layers are packages, not Maven modules, and a test keeps them apart. New projects use Java 21, Quarkus 3.40, Hibernate ORM with Panache and Flyway. No database is chosen for you: you define it when a feature first needs one.

For several services in one repository, use [`quarkus`](../quarkus/README.md) instead. The [root README](../README.md) compares the two.

## What's inside

| Path | Purpose |
|---|---|
| `AGENTS.md` | the rules: layers, feature shape, naming, tests, code style |
| `CLAUDE.md` | makes Claude Code load `AGENTS.md` |
| `.claude/skills/` | step-by-step guides, each with real code as an example |

| Skill | Use it to |
|---|---|
| `new-project` | create the project skeleton |
| `add-feature` | build a feature end to end, from the request to a checked endpoint |
| `add-use-case` | add only the business logic |
| `add-persistence` | define the database, or add or change a table, query or gateway |
| `add-endpoint` | add or change an endpoint or its errors |
| `write-use-case-test` | write a unit test in the house style |

## How to use

You need JDK 21 or newer and Bash (Git Bash on Windows). Maven comes with the project as `./mvnw`, which uses the JDK in `JAVA_HOME`.

### 1. Copy the template

Copy the rules and skills into your project's folder. Leave this README behind, because the project needs its own.

```bash
mkdir shop
cp -r AGENTS.md CLAUDE.md .claude shop/
cd shop
```

### 2. Create the project

Ask the agent:

> Create a project called shop on port 8104.

Or run the script yourself:

```bash
bash .claude/skills/new-project/scripts/scaffold.sh . shop 8104
```

You get:

```
shop/
├── pom.xml, mvnw, mvnw.cmd, .mvn/, .gitignore, .gitattributes
└── src/
    ├── main/java/com/ferry/shop/
    │   ├── domain/common/exception/   five shared exceptions
    │   ├── core/tools/                IdGenerator
    │   └── web/{config,tools}/        wiring, error mapping, ULID
    ├── main/resources/application.yaml
    └── test/java/com/ferry/shop/ModularityTest.java
```

It builds and starts right away, without a database. The `gateway` package appears with the first gateway.

### 3. Add a feature

Describe the behaviour and its rules:

> Add user registration: a unique username of 5 to 50 characters and a birth date at least 18 years ago. No login needed. Store it in PostgreSQL.

The agent picks `add-feature` from the request. In Claude Code you can also call it by name with `/add-feature`. If the request names no database and the project has none, the agent asks. You can also tell it to decide later, and it starts with an in-memory gateway.

For this request it produces:

| Layer | Files |
|---|---|
| `domain/user` | `Username`, `BirthDate`, `User` |
| `core/user` | `UserGateway`, `UserView` |
| `core/user/register` | `RegisterUserUseCase`, `DefaultRegisterUserUseCase`, `RegisterUserRequest`, `RegisterUserPresenter`, and the test |
| `gateway/user` | `UserJpa`, `UserPanacheRepository`, `PanacheUserGateway`, and `V1__users.sql` |
| `web/user` | `UserController`, plus wiring in `UseCaseConfig` |

### 4. Run it

Create the empty database first; Flyway creates the tables. Then:

```bash
./mvnw quarkus:dev
```

```bash
curl -i -X POST http://localhost:8104/api/users \
  -H 'Content-Type: application/json' \
  -d '{"username":"budi_santoso","birthDate":"1997-05-09"}'
```

```
HTTP/1.1 201 Created

{"id":"01MAX21J27GAH1V171GG3360XM","username":"budi_santoso","birthDate":"1997-05-09","joinedAt":"2026-12-28T00:50:40.324Z"}
```

Sending it again gives 409:

```json
{"type":"about:blank","title":"Conflict","status":409,"detail":"Username is already taken","instance":"/api/users"}
```

Swagger UI is at http://localhost:8104/q/swagger-ui in dev mode.

Elsewhere, override the database settings with `QUARKUS_DATASOURCE_USERNAME`, `QUARKUS_DATASOURCE_PASSWORD` and `QUARKUS_DATASOURCE_JDBC_URL`. The database kind is fixed when the app is built.

## How the layers are enforced

`ModularityTest` runs with the unit tests and fails the build when:

- a class sits outside `domain`, `core`, `gateway` and `web`
- a layer uses one further out, e.g. `core` uses `gateway`
- `domain` uses anything but the JDK
- `core` uses anything but the JDK, Lombok and `domain`

It reads bytecode, so annotations that exist only in source, such as Lombok's, go unnoticed in `domain`.

## More requests to try

- "Add an endpoint that looks up a user by username."
- "Add a nullable phone column to users."
- "Replace the in-memory user gateway with MySQL."
- "Write the missing tests for `DefaultUserDetailUseCase`."

## Adapting it

- **Java version**: `maven.compiler.release` in `.claude/skills/new-project/assets/pom.xml`, and the stack table in `AGENTS.md`.
- **Group id**: projects are created under `com.ferry`. The `new-project` skill lists what to rename.
- **Banner**: the "Code style" section of `AGENTS.md`, and the files under `new-project/assets`.
- **Other agents**: `AGENTS.md` is a common convention, but `.claude/skills/` is where Claude Code looks. Another agent follows the skills table in `AGENTS.md`, or needs the folder copied to its own location.
