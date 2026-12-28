# Clean templates

Templates for starting a Java backend with Clean Architecture. Each one holds rules and skills for a coding agent, and a script that creates the project skeleton, which works without an agent.

| Template | Use it for |
|---|---|
| [`quarkus`](quarkus/README.md) | several services in one repository |
| [`quarkus-modular`](quarkus-modular/README.md) | one application |

Both use Java 21, Quarkus 3.40 and Hibernate ORM with Panache, and leave the choice of database to you.

## Which one?

| | `quarkus` | `quarkus-modular` |
|---|---|---|
| Layers are | four Maven modules per service | packages in one Maven module |
| Boundaries checked by | the compiler | `ModularityTest` (ArchUnit) |
| Gateway port | one per feature | one per aggregate |
| Schema | Hibernate `update` | Flyway migrations |

## How to use

1. Pick a template and open its README.
2. Copy its `AGENTS.md`, `CLAUDE.md` and `.claude` into your project's folder.
3. Create the skeleton with the agent or the script, then add features.

Each README has the exact commands and an example request.
