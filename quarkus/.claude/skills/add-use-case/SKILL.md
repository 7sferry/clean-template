---
name: add-use-case
description: Add or change a use case in the domain and core modules of a Quarkus Clean Architecture service, including value objects, aggregate behaviour, domain exceptions, ports and wiring. Use when only the business logic is wanted, or as a step of add-feature. For a complete feature with storage and an endpoint, use add-feature.
---

# Add a use case

`references/example.md` has the domain and core files of a complete use case.

## Domain

- Add a value object for each input that has a rule, with its limits as constants and an `InvalidXxxException`.
- Add the behaviour to the aggregate: a static factory for creation, a method returning a new instance for a change.
- Put an exception used by one feature in that feature's domain package, and a shared one in `common/exception`.

A value object is rebuilt each time a row is read. Tightening its rule therefore makes older rows that break it unreadable, so check the stored data first.

## Core

Create the six files from the feature shape in `AGENTS.md`. In `DefaultXxxUseCase`, keep this order:

1. `request.validate()`
2. Build the value objects, which applies the domain rules.
3. Check the rules that need the gateway, and throw a domain exception when one fails.
4. Change state through the gateway.
5. `presenter.present(new XxxResponse(...))`

The gateway port takes and returns domain types, and has only the methods this feature uses. Don't reuse another feature's gateway port.

## Test

Write `DefaultXxxUseCaseTest` with the `write-use-case-test` skill, in the same change.

## Wire

Once the gateway has an implementation, add the gateway and then the use case to `<Svc>WebConfig`. Both methods return the interface:

```java
	@Produces
	@ApplicationScoped
	UserRegistrationGateway userRegistrationGateway(UserPanacheRepository userPanacheRepository, IdGenerator idGenerator){
		return new PanacheUserRegistrationGateway(userPanacheRepository, idGenerator);
	}

	@Produces
	@ApplicationScoped
	UserRegistrationUseCase userRegistrationUseCase(UserRegistrationGateway userRegistrationGateway){
		return new DefaultUserRegistrationUseCase(userRegistrationGateway);
	}
```
