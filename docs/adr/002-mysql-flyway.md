# ADR 002: MySQL 8 with Flyway owning the schema

**Status:** Accepted

**Context.** Claims data is relational (policy → claim → reserves, payments, events) and money must be exact. The schema needs review, version history and repeatable setup on every machine.

**Decision.** MySQL 8 (InnoDB, utf8mb4, UTC) in Docker Compose. Flyway SQL migrations are the only source of the schema; JPA runs with `ddl-auto=validate` and never changes it. Money is `DECIMAL(19,2)` in the database and `BigDecimal` in Java. Enum-like columns are `VARCHAR` + `CHECK` constraints. Migrations that already ran are never edited; changes go in a new version (e.g. V3).

**Alternatives.**
- Hibernate `ddl-auto=update`: no reviewable history, unsafe in production.
- PostgreSQL: equally good fit; MySQL was chosen as the target platform.
- MySQL `ENUM` columns: adding a value needs a table rebuild; `CHECK` is easier to change.
- Triggers for append-only audit: rejected, rules stay in the application (see README).

**Consequences.**
- Schema is reviewed as SQL in pull requests; startup fails fast if entities and schema drift.
- Every schema change needs a migration, also for small fixes.
- Seed data currently lives in V2/V3 and runs in every environment (known gap).
