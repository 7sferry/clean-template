---
name: new-service
description: Scaffold a new Quarkus Clean Architecture project, or add another service to an existing one, with its domain, core, gateway and web-service Maven modules. Use when starting a project from this template or adding a service or bounded context. Not for adding a feature to an existing service.
---

# New service

## 1. Settle the inputs

- **Service name**: one lowercase word (`user`, `catalog`). It becomes the folder, the package and the class prefix.
- **HTTP port**: not used by another service in the repo.
- **Database name**: snake_case, one database per service.

Ask only for what the request and the repo don't answer.

## 2. Run the script

From this skill's folder, in Bash (Git Bash on Windows):

```bash
scripts/scaffold.sh <repo-root> <service> <port> <database>
```

- Without a `pom.xml` in `<repo-root>`, it creates the root POM, the Maven wrapper, `.gitignore` and `utils/identity-generator`. The project takes the folder's name.
- With one, it reads the project name from it and leaves the shared files alone.
- Either way it creates `<service>-service/` with four modules and adds them to `<modules>`. It refuses to touch a service folder that exists.

The group id and base package are `com.ferry`. For another one, rename the packages, the folders and the `groupId` entries after scaffolding.

Two projects that share a group id and a service name also share Maven coordinates (`com.ferry:user-core:1.0.0`), so `./mvnw install` in one overwrites the other's artifacts in `~/.m2`. Give one of them its own group id.

## 3. Finish by hand

1. Give the user the `CREATE DATABASE` statement. Hibernate creates the tables on first start (`schema-management.strategy: update`).
2. Document the service in `README.md`: purpose, port, database, how to run it.
3. Continue with `add-feature`. The skeleton has no feature yet.

## What the skeleton contains

- `domain`: `NotFoundException`.
- `core`: `<Svc>Validation`, which gives request records their `validate()`.
- `gateway`: only the POM, with the Jandex plugin that lets Quarkus find entities and repositories.
- `web-service`: `<Svc>WebConfig`, `<Svc>WebExceptionHandler`, `ProblemDetail` and `application.yaml`.

There is no Dockerfile. When adding one, its base image must run the Java version in the root POM's `maven.compiler.release`.
