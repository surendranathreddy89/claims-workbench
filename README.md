# ProtectYou Claims Workbench

A workbench for insurance **claim adjusters**. An adjuster sees their caseload, opens a claim, moves it through its status flow, adjusts reserves, records payments and follows every change in an audit timeline.

- Claim types: **Motor** and **Property**
- Markets: 6 APAC markets, each with its own currency: SG (SGD), HK (HKD), MY (MYR), TH (THB), ID (IDR), PH (PHP)
- Claim numbers: `CLM-<MTR|PRP>-<market>-<year>-<6 digits>`, e.g. `CLM-MTR-SG-2026-000001`, running number per type, market and year

**Stack:** Java 17, Spring Boot 3.5, Spring Data JPA, Flyway, MySQL 8.4 · React 19 (JavaScript), Vite, TanStack Query, MUI, React Router.

## How to run

Prerequisites: Docker Desktop, JDK 17, Node 20+. Maven is not needed (wrapper included).

```powershell
# 1. Database (from the repo root). Flyway creates the schema and sample data on first backend start.
docker compose up -d --wait

# 2. Backend: http://localhost:8080, Swagger UI at http://localhost:8080/swagger-ui.html
cd backend
.\mvnw.cmd spring-boot:run

# 3. Frontend (second terminal): http://localhost:5173, /api is proxied to :8080
cd frontend
npm install
npm run dev
```

Tests (no Docker needed):

```powershell
cd backend;  .\mvnw.cmd test    # unit + web slice tests
cd frontend; npm test           # Vitest + React Testing Library + MSW
```

Reset the database to the sample data: `docker compose down -v` (deletes the data volume), then start again.

There is no login yet: pick the adjuster (`adj-001`, `adj-002`, `adj-003`) in the top bar. It is sent as the `X-Adjuster-Id` header on every request.

## Architecture

```mermaid
flowchart LR
    subgraph Browser
        UI["React SPA<br/>Vite · TanStack Query · MUI<br/>src/api/claimsApi.js"]
    end

    subgraph App["Spring Boot modular monolith"]
        direction TB
        API["REST /api/claims<br/>ProblemDetail errors"]
        subgraph Domains["packages by domain: com.protectyou.claims.*"]
            claim["claim<br/>status flow, changes, audit"]
            reserve["reserve<br/>reserves, payments, exposure"]
            policy["policy"]
            party["party<br/>claimants, repairers"]
            document["document<br/>(schema only)"]
            messaging["messaging<br/>(schema only)"]
            common["common<br/>markets, errors, money"]
        end
        API --> claim
        claim --> reserve
        claim --> policy
        claim --> party
    end

    DB[("MySQL 8.4<br/>schema owned by Flyway")]

    UI -- "JSON over HTTP<br/>X-Adjuster-Id" --> API
    Domains -- "JPA + JDBC" --> DB
```

- **One deployable, packages by domain** instead of by layer ([ADR 001](docs/adr/001-modular-monolith.md)). The `claim` package owns every change to a claim, because the claim is the consistency and locking boundary.
- **Reads:** the caseload list and exposure use plain SQL (`NamedParameterJdbcTemplate`): one query for the page, one for the exposure of all claims on the page (no N+1). Detail uses a JPA fetch join.
- **Writes:** JPA entities. `claim_event`, `reserve` and `payment` are insert-only (`@Immutable` entities, repositories without update/delete).
- **API contract:** records as DTOs, entities are never returned. OpenAPI at `/v3/api-docs`.

## API

All endpoints are under `/api/claims`. Changes need the `X-Adjuster-Id` header and the claim `version` the client loaded.

| Method | Path | Description |
|---|---|---|
| GET | `/api/claims` | Caseload page. Filters: `status`, `priority`, `market`, `type` (repeatable), `assignee` (`me` = header, `unassigned`, or an id). Paging `page`, `size` (1–100). Sorted by priority (URGENT → LOW), then oldest reported. Each row has days open and outstanding / paid / incurred. |
| GET | `/api/claims/{id}` | Claim detail: policy, claimant, exposure split by INDEMNITY / EXPENSE / total, `allowedTransitions` (with `reasonRequired` and `blockedReason`), `version`. |
| GET | `/api/claims/{id}/timeline` | All claim events (audit trail), newest first. |
| POST | `/api/claims/{id}/transitions` | Change status. Body `{targetStatus, reason, version}`. Reason required for REJECTED, REOPENED, AWAITING_INFO. |
| POST | `/api/claims/{id}/reserves` | Set the new outstanding reserve for a category. Body `{category, amount, reason, version}`. The new incurred (paid + outstanding) may not exceed the policy coverage limit. |
| POST | `/api/claims/{id}/payments` | Record a payment. Body `{category, amount, paidDate, version}`. Lowers that category's reserve by the amount; may not exceed it. |

Reserves and payments are not allowed on SETTLED, CLOSED or REJECTED claims (a closed claim must be reopened first). The detail response carries `financialChangesBlockedReason`, and the UI hides the forms and shows that reason.

Status flow: `FNOL → UNDER_REVIEW → (AWAITING_INFO ↔ UNDER_REVIEW) → APPROVED → IN_REPAIR → SETTLED → CLOSED`, with `APPROVED → SETTLED` (cash / total loss), `UNDER_REVIEW → REJECTED → CLOSED` and `CLOSED → REOPENED → UNDER_REVIEW`. SETTLED and CLOSED need total outstanding = 0. The rules live in one plain Java class, `ClaimStatusTransitions`; the UI only shows what `allowedTransitions` returns.

Error codes: `400` invalid input or missing header · `404` unknown claim · `409` stale version · `422` business rule broken (transition not allowed, outstanding not 0, incurred above coverage limit, payment above reserve, reserve or payment on a finished claim).

## Key decisions

| ADR | Decision |
|---|---|
| [001](docs/adr/001-modular-monolith.md) | Modular monolith, packages by domain |
| [002](docs/adr/002-mysql-flyway.md) | MySQL 8 with Flyway owning the schema, `ddl-auto=validate` |
| [003](docs/adr/003-react-javascript-tanstack-query.md) | React in JavaScript, TanStack Query for server state |
| [004](docs/adr/004-optimistic-locking.md) | Optimistic locking with a claim version, 409 on conflict |
| [005](docs/adr/005-reserve-rows-as-snapshots.md) | Reserve rows are snapshots, never summed |

Other rules: money is always `DECIMAL(19,2)` / `BigDecimal` (and a decimal string in the frontend forms, never a JS float); UTC everywhere (JVM, JDBC, MySQL, JSON); no database triggers.

**Append-only audit.** `claim_event` is append-only, enforced in the application: the repository exposes only insert and read. In production the application's database user should be granted only `INSERT, SELECT` on `claim_event` (and on `reserve` and `payment`), so the database refuses updates and deletes as well.

## Questions

### What is synchronous and what is asynchronous?

Today **everything is synchronous**: each request runs in one database transaction and returns the updated claim. A status change, reserve or payment is either fully saved, including its audit events, or not saved at all.

Two parts are designed to be **asynchronous**, and the schema is ready for them:
- **Document upload:** the file is stored and the row created as `PENDING_SCAN`; a background virus scan later sets `AVAILABLE` or `REJECTED`. The upload request does not wait for the scan.
- **Messages to repairers:** an outbound message is saved as `QUEUED` in the same transaction as the user action, and a background worker delivers it (`SENT` or `FAILED`, with `retry_count`). A slow or failing repairer system never blocks the adjuster. Inbound messages are stored as `RECEIVED`.

### How is liability exposure calculated?

Reserve rows are **snapshots**: each row is the new outstanding amount for one claim and category, not a change ([ADR 005](docs/adr/005-reserve-rows-as-snapshots.md)).

- **Outstanding** (per category) = amount of the latest reserve row, by `created_at`, then `id`
- **Paid** (per category) = sum of the payments
- **Incurred** = paid + outstanding
- Claim totals = INDEMNITY + EXPENSE

Recording a payment inserts a new reserve row (old outstanding − payment, never below 0) in the same transaction, so a paid amount is never also counted as outstanding.

The **policy coverage limit** is checked against incurred: a reserve change is rejected (422) if paid + the new outstanding of both categories would be above the limit, e.g. "Incurred would be SGD 85,000.01 (paid SGD 30,000.00 + outstanding SGD 55,000.01), above the policy coverage limit of SGD 85,000.00". A change that lowers incurred is always allowed, so a claim already above the limit can be corrected. A payment needs no check: it moves money from outstanding to paid, and incurred stays the same.

Example, claim 7 (HKD): INDEMNITY reserve rows 850,000 → 1,250,000 → 850,000 and a payment of 400,000; EXPENSE reserve 45,000. Outstanding = 850,000 + 45,000 = **895,000**, paid = **400,000**, incurred = **1,295,000**. (Summing the reserve rows would wrongly give 2,995,000 outstanding.)

### How are failures handled?

- **Concurrent changes:** optimistic locking on `claim.version` ([ADR 004](docs/adr/004-optimistic-locking.md)). A stale version returns **409** and nothing is saved. The UI shows "This claim was updated by someone else" with a Reload button and disables the actions until reload.
- **Transactions:** every change is one transaction. A payment writes the payment, the lower reserve row, two events and the version bump together, or nothing.
- **Error format:** every error is an RFC 9457 **ProblemDetail** (`title`, `status`, `detail`, plus fields such as `allowedTransitions` or `currentVersion`). Messages are written for the user, e.g. "size must be between 1 and 100" or the list of allowed enum values. The frontend shows the `detail` next to the form that caused it.
- **Stale data:** after every successful change the frontend updates the claim from the response and refetches the timeline and caseload lists. Other data is considered fresh for 30 seconds.
- **Retries:** reads retry twice on network errors and 5xx, never on 4xx. Changes are never retried automatically, because a retried change with an old version would only get another 409, and a repeated payment must be a deliberate user action.

## Known gaps and next steps

- **Documents and messaging:** tables, entities and repositories exist (`document`, `message`), but no API or UI yet, and the async scan and delivery workers are not built.
- **Real authentication:** `X-Adjuster-Id` is a stand-in. Next: OAuth2/OIDC, adjuster id from the token, and access rules (e.g. only the assigned adjuster or a team lead may change a claim).
- **Seed data in migrations:** V2/V3 insert sample data and would run in every environment. Move them to a dev-only Flyway location (e.g. `db/seed`, enabled only in a `dev` profile).
- **Reference tables:** markets, currencies, statuses and categories are Java enums plus `CHECK` constraints. Adding a market needs a code change and a migration; reference tables would make this data-driven.
- **Swagger in production:** springdoc is always on; disable it (`springdoc.api-docs.enabled=false`) or protect it outside dev.
- **Money in JSON:** amounts are JSON numbers. The frontend formats them with JavaScript numbers, which lose precision above about 9 × 10^15 (possible for large IDR amounts). Next: send money as strings in responses too, and format with a decimal library.
- **Integration tests:** tests are unit and web-slice tests. The SQL (exposure query, list filters, migrations) should be tested against a real MySQL with Testcontainers.
- **Repairer integration:** no real repairer system yet; outbound delivery needs an adapter, retries with backoff and a dead-letter state.
- **Flyway and MySQL 8.4:** Spring Boot 3.5 manages Flyway 11.7.2, which logs a warning at startup that MySQL 8.4 is newer than the versions it has been tested with. It works, but upgrade Flyway (or Spring Boot) before production.
