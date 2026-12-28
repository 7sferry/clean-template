---
name: add-persistence
description: Add or change a JPA entity, Panache repository, query or gateway implementation in the gateway module of a Quarkus Clean Architecture service. Use for new tables or columns, new queries, and implementing an XxxGateway port, including ports backed by something other than the database.
---

# Add persistence

`references/example.md` has a complete entity, repository and gateway.

## Entity: `gateway/<aggregate>/entity/XxxJpa`

- Annotate with `@Getter @Setter @EqualsAndHashCode(of = "id") @Entity @Table(name = "snake_plural")`.
- `@Id String id`, `length = 50`, no `@GeneratedValue`.
- State `nullable` and `length` on columns. Name unique constraints `uk_<table>_<column>`.
- Include the audit block. `createdBy` and `createdAt` are `updatable = false`.
- Write column names in camelCase only; the naming strategy turns `birthDate` into `birth_date`.
- Add two static mappers that use accessors only: `construct(String id, Xxx domain)` returns the entity, and `construct(XxxJpa saved)` returns the domain object.

## Repository: `gateway/<aggregate>/repository/XxxPanacheRepository`

- `@ApplicationScoped`, implements `PanacheRepositoryBase<XxxJpa, String>`.
- One repository per entity, shared by the gateways of every feature.
- It speaks entities and primitives, not domain types.
- Use named parameters. Never concatenate a value into a query.
- Reads filter on `deleted is false`, and the method name says so. Uniqueness checks count deleted rows as well.

## Gateway: `gateway/<aggregate>/<Implementation>XxxGateway`

- The prefix names the technology: `Panache`, `Redis`, `Http`.
- A plain class with `@RequiredArgsConstructor` and no CDI annotation. It is produced in `<Svc>WebConfig`.
- It translates and stores. Business decisions stay in the use case.
- **Create**: generate the id with `IdGenerator`, build the entity, `persistAndFlush`, return the mapped entity.
- **Update**: load the managed entity, set the changed fields plus `updatedBy` and `updatedAt`, `flush`, return the mapped entity. Don't pass an entity built by `construct(id, domain)` to `persist`: it has an existing id and is detached.
- **Delete**: an update that sets `deleted`.
- It opens no transaction. The controller has already started one.

## Check

- **Existing table**: the `update` strategy adds tables and columns but never renames, drops or retypes them. A new `nullable = false` column also fails on a table that has rows. Give the user the SQL for those cases.
- **Concurrent creates**: two requests can both pass an `existsBy...` check. The unique constraint stops the second one, which comes out as a 500 unless the violation is translated to the domain exception.
- **New module with entities or beans**: it needs `jandex-maven-plugin`, as in the `<svc>-gateway` POM.
