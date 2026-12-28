---
name: new-project
description: Scaffold a new Quarkus Clean Architecture project as one Maven module, with domain, core, gateway and web packages and a test that enforces the layers. Use when starting a project from this template. Not for adding a feature to an existing project.
---

# New project

## 1. Settle the inputs

- **App name**: lowercase words joined by hyphens (`shop`, `my-shop`). It becomes the artifact id, and without hyphens the package: `com.ferry.myshop`.
- **HTTP port**: free on the developer's machine.

Ask only for what the request doesn't answer.

## 2. Run the script

From this skill's folder, in Bash (Git Bash on Windows):

```bash
scripts/scaffold.sh <project-root> <app> <port>
```

It stops if `<project-root>` already has a `pom.xml` or `src`. Any other file that exists is kept and reported, so merge that one by hand.

The group id and base package are `com.ferry`. For another one, rename the packages, the folders, the `groupId` and `BASE` in `ModularityTest` after scaffolding.

## 3. Finish by hand

1. Write a `README.md`: purpose, port, how to run it.
2. Leave the database undefined. The skeleton builds and starts without one, and `add-persistence` defines it when the first entity needs it.
3. Continue with `add-feature`. The skeleton has no feature yet.

## What the skeleton contains

- `domain/common/exception`: the five shared exceptions.
- `core/tools`: the `IdGenerator` port.
- `web/config`: `UseCaseConfig` (empty), `ToolConfig`, `WebExceptionHandler`, `ProblemDetail`.
- `web/tools`: `UlidIdGenerator`, `ResponseHolder`.
- `ModularityTest`: the layer rules.
- `gateway` doesn't exist until the first gateway is added.

The project targets Java 21. To change that, set `maven.compiler.release` in the POM and update the version in `AGENTS.md`.

There is no Dockerfile. When adding one, its base image must run the version in `maven.compiler.release`.
