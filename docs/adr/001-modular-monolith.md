# ADR 001: Modular monolith, packages by domain

**Status:** Accepted

**Context.** One small team, one database, and changes that must be consistent across claim, reserve, payment and audit data (e.g. a payment writes a payment, a lower reserve, two events and a version bump together).

**Decision.** One Spring Boot application, packaged by domain instead of by layer: `claim`, `policy`, `party`, `reserve`, `document`, `messaging`, `common`. Each package holds its own entities, repositories, services and DTOs. The `claim` package owns changes to a claim (status, reserves, payments), because the claim is the consistency and locking boundary.

**Alternatives.**
- Microservices (claims, finance, documents): independent deploys, but distributed transactions or sagas for what is now one local transaction.
- Packages by layer (`controller`, `service`, `repository`): familiar, but every feature touches every package and module borders disappear.

**Consequences.**
- One deploy, one transaction per request, simple local development.
- Package borders are kept by convention only; ArchUnit or Spring Modulith could enforce them later.
- A domain can still be split out later along its package border if it needs to scale separately (e.g. documents, messaging).
