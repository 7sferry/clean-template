---
name: add-use-case
description: Add or change a use case in the domain and core packages of a single-module Quarkus Clean Architecture project, including value objects, aggregate behaviour, ports, collaborators and wiring. Use when only the business logic is wanted, or as a step of add-feature. For a complete feature with storage and an endpoint, use add-feature.
---

# Add a use case

`references/example.md` has the domain and core files of a complete use case.

## Domain

- Add a value object for each input that has a rule, with its limits as constants. It throws `InvalidInputException` with a message the client can act on.
- Add the behaviour to the aggregate: a static factory for creation, a method returning a new instance for a change.
- Use only the JDK, without Lombok.

## Core

Create the files from the feature shape in `AGENTS.md` in `core/<aggregate>/<feature>`. In `DefaultXxxUseCase`, keep this order:

1. Reject a null request with `InvalidInputException`.
2. Build the value objects, which applies the domain rules.
3. Check the rules that need a gateway, and throw a domain exception when one fails.
4. Change state through the gateway.
5. `presenter.present(...)`

Return a shared `<Aggregate>View` when other features show the same data, and an `XxxResponse` otherwise. Its fields go to the client as they are, so leave out anything internal or secret.

The gateway port is shared by the aggregate's features. Add a method to it only when no existing one fits. It takes and returns domain records and plain values.

## Collaborators and tools

- **Logic needed by several use cases**: an interface and a `Default<Name>` in `core/<aggregate>`, with its own test.
- **Something technical**: a port in `core/tools`, implemented outside `core` and produced in `ToolConfig`.

## Test

Write `DefaultXxxUseCaseTest` with the `write-use-case-test` skill, in the same change.

## Wire

Once the gateway has an implementation, add the use case to `UseCaseConfig`. The method returns the interface and takes interfaces:

```java
	@Produces
	@ApplicationScoped
	RegisterUserUseCase registerUserUseCase(UserGateway userGateway, IdGenerator idGenerator){
		return new DefaultRegisterUserUseCase(userGateway, idGenerator);
	}
```

A collaborator is produced the same way.
