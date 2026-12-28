---
name: add-feature
description: Add a feature or use case to a Quarkus Clean Architecture service, from the domain through core, gateway and web-service, with wiring and tests. Use when asked for new business behaviour such as "add user registration" or "let users deactivate their account". For a change inside one layer only, use add-persistence, add-endpoint or write-use-case-test.
---

# Add a feature

Work from the inside out, so each layer compiles against the one before it. `references/example.md` has the domain and core files of a complete feature.

## 1. Settle the behaviour

Write down the input, the result, every rule, and what happens when each rule is broken. Read an existing feature of the same service and match it. Ask the user only about business rules the request leaves open.

Name the feature after what it does, as a noun: `user/registration`, `user/detail`, `user/deactivation`.

## 2. Domain

- Add a value object for each input that has a rule, with its limits as constants and an `InvalidXxxException`.
- Add the behaviour to the aggregate: a static factory for creation, a method returning a new instance for a change.
- Put an exception used by one feature in that feature's domain package, and a shared one in `common/exception`.

A value object is rebuilt each time a row is read. Tightening its rule therefore makes older rows that break it unreadable, so check the stored data first.

## 3. Core

Create the six files. In `DefaultXxxUseCase`, keep this order:

1. `request.validate()`
2. Build the value objects, which applies the domain rules.
3. Check the rules that need the gateway, and throw a domain exception when one fails.
4. Change state through the gateway.
5. `presenter.present(new XxxResponse(...))`

The gateway port takes and returns domain types, and has only the methods this feature uses. Don't reuse another feature's gateway port.

## 4. Test

Write `DefaultXxxUseCaseTest` with the `write-use-case-test` skill.

## 5. Gateway

Write `<Implementation>XxxGateway` with the `add-persistence` skill.

## 6. Web

Add the controller, presenter, response body and exception mappings with the `add-endpoint` skill.

## 7. Wire

In `<Svc>WebConfig`, add the gateway and then the use case. Both methods return the interface:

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

## Done when

- [ ] `domain` and `core` import nothing from Quarkus, CDI, JPA, JAX-RS or OpenAPI
- [ ] every new domain exception is mapped in `<Svc>WebExceptionHandler`
- [ ] the gateway and the use case are both produced in `<Svc>WebConfig`
- [ ] every rule from step 1 has a test
- [ ] `README.md` lists the feature and its endpoint
- [ ] every new file has one banner
