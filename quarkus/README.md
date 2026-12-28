# Quarkus clean template

Rules and skills that let a coding agent build Java services with Clean Architecture on Quarkus. It also has a script that creates the project skeleton, which works without an agent.

New projects use Java 21, Quarkus 3.40 and Hibernate ORM with Panache. No database is chosen for you: you define it when a feature first needs one.

## What's inside

| Path | Purpose |
|---|---|
| `AGENTS.md` | the rules: layers, feature shape, naming, tests, code style |
| `CLAUDE.md` | makes Claude Code load `AGENTS.md` |
| `.claude/skills/` | step-by-step guides, each with real code as an example |

| Skill | Use it to |
|---|---|
| `new-service` | start a project, or add a service to one |
| `add-feature` | build a feature end to end, from the request to a checked endpoint |
| `add-use-case` | add only the business logic |
| `add-persistence` | define the database, or add or change an entity, query or gateway |
| `add-endpoint` | add or change an endpoint or its errors |
| `write-use-case-test` | write a unit test in the house style |

## How to use

You need JDK 21 or newer and Bash (Git Bash on Windows). Maven comes with the project as `./mvnw`.

### 1. Copy the template

Copy the rules and skills into your project's folder, new or existing. Leave this README behind, because the project needs its own.

```bash
mkdir my-shop
cp -r AGENTS.md CLAUDE.md .claude my-shop/
cd my-shop
```

If the project already has an `AGENTS.md` or `CLAUDE.md`, merge them by hand.

### 2. Create a service

Ask the agent:

> Create a user service on port 8004.

Or run the script yourself:

```bash
bash .claude/skills/new-service/scripts/scaffold.sh . user 8004
```

You get:

```
my-shop/
├── pom.xml, mvnw, mvnw.cmd, .mvn/, .gitignore
├── user-service/
│   ├── user-domain/
│   ├── user-core/
│   ├── user-gateway/
│   └── user-web-service/
└── utils/identity-generator/
```

It builds and starts right away, without a database. Run the script again with another name and port to add a second service.

### 3. Add a feature

Describe the behaviour and its rules:

> Add user registration: a unique username of 5 to 50 characters and a birth date at least 18 years ago. No login needed. Store it in MySQL.

The agent picks `add-feature` from the request. In Claude Code you can also call it by name with `/add-feature`. If the request names no database and the service has none, the agent asks. You can also tell it to decide later, and it starts with an in-memory gateway.

For this request it produces:

| Layer | Files |
|---|---|
| domain | `Username`, `BirthDate`, `User`, `InvalidUsernameException`, `InvalidBirthDateException`, `UsernameAlreadyTakenException` |
| core | `UserRegistrationUseCase`, `DefaultUserRegistrationUseCase`, `UserRegistrationRequest`, `UserRegistrationResponse`, `UserRegistrationGateway`, `UserRegistrationPresenter`, and the test |
| gateway | `UserJpa`, `UserPanacheRepository`, `PanacheUserRegistrationGateway` |
| web-service | `UserRegistrationController`, `WebUserRegistrationPresenter`, `UserRegistrationRestResponse`, plus wiring and error mapping |

### 4. Define the database

The agent does this as part of the first feature that stores data. To do it yourself:

1. Add the driver to `user-service/user-gateway/pom.xml`:

   ```xml
   <dependency>
       <groupId>io.quarkus</groupId>
       <artifactId>quarkus-jdbc-mysql</artifactId>
   </dependency>
   ```

   Others are `quarkus-jdbc-postgresql`, `-mariadb`, `-mssql`, `-oracle`, `-db2` and `-h2`.

2. Add the datasource and Hibernate settings under `quarkus:` in `user-service/user-web-service/src/main/resources/application.yaml`:

   ```yaml
     datasource:
       db-kind: mysql
       username: root
       password: secret
       jdbc:
         url: jdbc:mysql://localhost:3306/my_shop_user
     hibernate-orm:
       physical-naming-strategy: org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy
       schema-management:
         strategy: update
       log:
         sql: true
   ```

3. Create the empty database. Hibernate creates the tables on first start.

Elsewhere, override these with `QUARKUS_DATASOURCE_USERNAME`, `QUARKUS_DATASOURCE_PASSWORD` and `QUARKUS_DATASOURCE_JDBC_URL`. The database kind is fixed when the app is built.

### 5. Run it

```bash
./mvnw install
./mvnw quarkus:dev -pl user-service/user-web-service
```

Then call it:

```bash
curl -i -X POST http://localhost:8004/public/user/registration \
  -H 'Content-Type: application/json' \
  -d '{"username":"budi_santoso","birthDate":"1997-05-09"}'
```

```
HTTP/1.1 201 Created

{"id":"01MAWZ6P75BNZXYQA2FP8QGDHR","username":"budi_santoso","status":"Active","joinedAt":1798416062689}
```

Sending it again gives 409:

```json
{"type":"about:blank","title":"Conflict","status":409,"detail":"Username already taken: budi_santoso","instance":"/public/user/registration"}
```

Swagger UI is at http://localhost:8004/q/swagger-ui in dev mode.

## More requests to try

- "Add a user detail endpoint that looks up an active user by username."
- "Add a nullable phone column to users."
- "Return 409 instead of 500 when two registrations race for the same username."
- "Replace the in-memory gateways of the user service with PostgreSQL."
- "Write the missing tests for `DefaultUserDetailUseCase`."
- "Add a catalog service on port 8005."

## Adapting it

- **Java version**: `java.version` and `maven.compiler.release` in `.claude/skills/new-service/assets/root/pom.xml`, and the stack table in `AGENTS.md`.
- **Group id**: projects are created under `com.ferry`. Give each project its own if two of them have a service with the same name, because `./mvnw install` would overwrite one with the other in `~/.m2`.
- **Banner**: the "Code style" section of `AGENTS.md`, and the files under `new-service/assets`.
- **Other agents**: `AGENTS.md` is a common convention, but `.claude/skills/` is where Claude Code looks. Another agent follows the skills table in `AGENTS.md`, or needs the folder copied to its own location.
