---
name: add-persistence
description: Add or change a Flyway migration, JPA entity, Panache repository, query or gateway implementation in the gateway package of a single-module Quarkus Clean Architecture project. Use for choosing the database, new tables or columns, new queries, and implementing a gateway port, including ports backed by something other than the database.
---

# Add persistence

`references/example.md` has a complete migration, entity, repository and gateway.

## Database: define it once

A new project has no database, and an entity needs one. Before adding the first entity:

1. Use the database the user names. Ask if they haven't, and don't pick one for them.
2. Add the driver and Flyway to the POM, without versions:

   | Database | `io.quarkus` | also `org.flywaydb` |
   |---|---|---|
   | PostgreSQL | `quarkus-jdbc-postgresql`, `quarkus-flyway` | `flyway-database-postgresql` |
   | MySQL | `quarkus-jdbc-mysql`, `quarkus-flyway` | `flyway-mysql` |
   | MariaDB | `quarkus-jdbc-mariadb`, `quarkus-flyway` | `flyway-mysql` |
   | SQL Server | `quarkus-jdbc-mssql`, `quarkus-flyway` | `flyway-sqlserver` |
   | Oracle | `quarkus-jdbc-oracle`, `quarkus-flyway` | `flyway-database-oracle` |
   | Db2 | `quarkus-jdbc-db2`, `quarkus-flyway` | `flyway-database-db2` |
   | H2 | `quarkus-jdbc-h2`, `quarkus-flyway` | none |

3. Add the settings under `quarkus:` in `application.yaml`, with local values:

   ```yaml
     datasource:
       db-kind: <postgresql | mysql | mariadb | mssql | oracle | db2 | h2>
       username: <user>
       password: <password>
       jdbc:
         url: <jdbc-url>
     flyway:
       migrate-at-start: true
     hibernate-orm:
       schema-management:
         strategy: validate
   ```

4. Document the database in `README.md`, with the statement that creates it.

If the user wants to decide later, write an `InMemory<Aggregate>Gateway` over a `ConcurrentHashMap` and add no entity. The feature then works, but its data is lost on restart; say so. Replacing it later changes only `gateway`.

A database that Hibernate ORM doesn't support gets its own client and prefix, e.g. `MongoUserGateway`. The migration, entity and repository rules below don't apply to it.

## Migration: `src/main/resources/db/migration/V<n>__<what>.sql`

- Take the next free number. Never edit a migration that has been applied; add another.
- Write plain SQL for the chosen database. Name constraints and indexes as in `AGENTS.md`, and index the columns that queries filter on.
- A new `not null` column on a table with rows needs a default or a backfill in the same migration.
- The app doesn't start when an entity and its table disagree on a table, column or type.

## Entity: `gateway/<aggregate>/XxxJpa`

- Annotate with `@Getter @Setter @EqualsAndHashCode(of = "id") @Entity @Table(name = "snake_plural")`.
- `@Id String id`, `length = 26` for a ULID, no `@GeneratedValue`.
- State `nullable` and `length`, and the column name when it has more than one word: `@Column(name = "birth_date")`.
- Include `version` (`@Version Integer`), `createdAt` (`updatable = false`) and `updatedAt`.

## Repository: `gateway/<aggregate>/XxxPanacheRepository`

- `@ApplicationScoped`, implements `PanacheRepositoryBase<XxxJpa, String>`.
- It speaks entities and plain values, not domain types.
- Bind parameters. Never concatenate a value into a query.

## Gateway: `gateway/<aggregate>/Panache<Aggregate>Gateway`

- `@ApplicationScoped` and `@RequiredArgsConstructor`; it needs no producer.
- It translates and stores. Business decisions stay in the use case.
- `save` covers create and update: load the entity by id or make a new one, set its fields, `persistAndFlush`, return the mapped record.
- Two requests can both pass a check such as `isUsernameTaken`. Catch Hibernate's `ConstraintViolationException` around the flush and throw `ConflictException`. When the table has several constraints, look at `getConstraintName()` first.
- When deleted rows must be kept, add a nullable `deleted_at` and leave those rows out of every read.
- It opens no transaction. The controller method has already started one.

## Check

Give the user the command that applies the migration and checks the entities against it: `./mvnw quarkus:dev`.
