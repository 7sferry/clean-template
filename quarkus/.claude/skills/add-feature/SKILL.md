---
name: add-feature
description: Deliver a complete feature in a Quarkus Clean Architecture service, from the request through domain, core, tests, gateway, endpoint, wiring and README to a checked result. Use when asked for new behaviour that a client can call, such as "add user registration" or "let users look up their profile". For work inside one layer, use add-use-case, add-persistence, add-endpoint or write-use-case-test.
---

# Add a feature, end to end

Work from the inside out, so each layer compiles against the one before it. Read each skill named below when you reach its step. `references/example.md` shows a whole feature, user detail, in one place.

## 1. Agree on the contract

Read `AGENTS.md` and one existing feature of the same service. Then write down:

- **Name**: a noun under its aggregate, e.g. `user/detail`
- **Endpoint**: method, path, and whether it needs a token
- **Input**: each field, its type and its rules
- **Result**: the success status and each response field
- **Failures**: each broken rule, its exception and its status

Fill gaps in style from the existing features. Ask the user about business rules and access that the request leaves open. If the service doesn't exist yet, run `new-service` first. If the feature stores data and the service has no database yet, ask which one to use; `add-persistence` explains how to define it.

## 2. Build it

| Step | Skill | Result |
|---|---|---|
| 1. Domain and core | `add-use-case` | value objects, exceptions, the six core files |
| 2. Test | `write-use-case-test` | one test for each rule, one for success |
| 3. Gateway | `add-persistence` | `<Implementation>XxxGateway`, plus entity and repository changes |
| 4. Web | `add-endpoint` | controller, presenter, response body, exception mapping |
| 5. Wiring | `add-use-case`, "Wire" | gateway and use case in `<Svc>WebConfig` |
| 6. Documentation | none | the feature and its endpoint in `README.md` |

A feature that only reads usually needs no new domain type, entity or repository. Reuse what is there.

## 3. Check it

Go through the list by reading the code:

- [ ] `domain` and `core` import nothing from Quarkus, CDI, JPA, JAX-RS or OpenAPI
- [ ] every failure in the contract has a test, unless only the web layer can cause it
- [ ] every new domain exception is mapped in `<Svc>WebExceptionHandler`
- [ ] the gateway and the use case are both produced in `<Svc>WebConfig`
- [ ] a missing request body gives 400
- [ ] the `@APIResponse` list matches the statuses in the contract
- [ ] every new file has one banner

Then check it by running it, if the user asked for that. Otherwise give them the commands:

```bash
./mvnw install
./mvnw quarkus:dev -pl <svc>-service/<svc>-web-service
```

Add one `curl` call for success and one for each failure in the contract, with the status to expect.

## 4. Report

State the endpoint, what was checked and what was not, any SQL the user has to run, and a commit message.
