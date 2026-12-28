---
name: add-feature
description: Deliver a complete feature in a single-module Quarkus Clean Architecture project, from the request through domain, core, tests, gateway, endpoint, wiring and README to a checked result. Use when asked for new behaviour that a client can call, such as "add user registration" or "let users look up their profile". For work inside one layer, use add-use-case, add-persistence, add-endpoint or write-use-case-test.
---

# Add a feature, end to end

Work from the inside out. Read each skill named below when you reach its step. `references/example.md` shows a whole feature, user detail, in one place.

## 1. Agree on the contract

Read `AGENTS.md` and one existing feature. Then write down:

- **Name**: the aggregate and the feature, e.g. `user/detail`
- **Endpoint**: method, path, and whether it needs a token
- **Input**: each field, its type and its rules
- **Result**: the success status and each response field
- **Failures**: each broken rule, its exception and its status

Fill gaps in style from the existing features. Ask the user about business rules and access that the request leaves open. If the project doesn't exist yet, run `new-project` first. If the feature stores data and the project has no database yet, ask which one to use; `add-persistence` explains how to define it.

## 2. Build it

| Step | Skill | Result |
|---|---|---|
| 1. Domain and core | `add-use-case` | value objects, aggregate, ports, the use case files |
| 2. Test | `write-use-case-test` | one test for each rule, one for success |
| 3. Gateway | `add-persistence` | migration, entity, repository, gateway |
| 4. Web | `add-endpoint` | controller method, body or presenter if needed |
| 5. Wiring | `add-use-case`, "Wire" | the use case in `UseCaseConfig` |
| 6. Documentation | none | the feature and its endpoint in `README.md` |

A feature that only reads usually needs no new domain type, migration or entity. Reuse what is there.

## 3. Check it

Go through the list by reading the code:

- [ ] `domain` imports only the JDK, and `core` only the JDK, Lombok and `domain`
- [ ] every failure in the contract has a test, unless only the web layer can cause it
- [ ] the use case is produced in `UseCaseConfig`
- [ ] every controller method that writes is `@Transactional`
- [ ] a missing request body gives 400
- [ ] the documented responses match the statuses in the contract
- [ ] every new Java file has one banner

Then check it by running it, if the user asked for that. Otherwise give them the commands:

```bash
./mvnw test
./mvnw quarkus:dev
```

Add one `curl` call for success and one for each failure in the contract, with the status to expect.

## 4. Report

State the endpoint, what was checked and what was not, any migration that was added, and a commit message.
