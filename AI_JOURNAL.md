\# AI Working Journal — ProtectYou Claims Workbench



\### Entry 0 — 16 Dec, 15:00 — Planning and stack decisions

\- \*\*Asked AI:\*\* break down the brief into a step by step plan and suggest a stack.

\- \*\*AI suggested:\*\* modular monolith, PostgreSQL + Flyway, React + TypeScript + TanStack Query, Java 21.

\- \*\*Decision:\*\* Modified

&#x20; - Java 21 → \*\*Java 17\*\*: LTS version I work with, supported by Spring Boot 3. ⚠

&#x20; - PostgreSQL → \*\*MySQL 8\*\*: database I am most familiar with; InnoDB gives transactions and row locking, enough for this design. ⚠

&#x20; - \*\*Flyway:\*\* Chose Flyway for schema + Spring Data JPA with ddl-auto=validate, so schema is versioned and mismatches fail at startup.

\- \*\*Kept:\*\* modular monolith — microservices add overhead with no benefit at this size.

\- \*\*Scope:\*\* motor and property claims only (as per brief). No real login (adjuster id from header). Files on local disk.



\### Entry 1 — 16 Dec, 15:43 — AI agent for scaffolding

\- \*\*Decision:\*\* use Claude Code (CLI, in project folder) to generate code step by step.

&#x20; STS for running/debugging backend, VS Code for frontend.

\- \*\*Control:\*\* switched off auto mode so every file change needs my approval. Told the agent not to commit —

&#x20; I review, run and commit each step myself.





\### Entry 2 — 16 Dec, 15:52–16:05 — Backend scaffold

\- \*\*Asked AI:\*\* Spring Boot 3 / Java 17 project with MySQL, Flyway, domain packages, Maven wrapper.

\- \*\*AI did:\*\* found that Spring Initializr now only offers Boot 4.x, so it kept my Boot 3 rule and wrote

&#x20; the pom by hand with Spring Boot 3.5.16 (latest 3.x) and springdoc 2.10.2, and checked on Maven Central

&#x20; that this springdoc version is built for that exact Boot version. Checked the Maven wrapper script

&#x20; before adding it.

\- \*\*Decision:\*\* Accepted

\- \*\*Reviewed:\*\* flyway-mysql present, mysql-connector-j (current driver), ddl-auto=validate,

&#x20; open-in-view=false, DB credentials overridable by env variables, UTC set in MySQL, JDBC, Hibernate,

&#x20; Jackson and JVM. Also added .gitattributes so mvnw keeps LF line endings on Windows.

\- \*\*Verified:\*\* app started against MySQL in Docker, Swagger UI opened.

\- \*\*Noted for Known Gaps:\*\* local DB passwords in docker-compose (fine for dev, use secrets in production).





\### Entry 3 — 16 Dec, 16:13–16:49 — DB tables and sample data

\- Asked AI for Flyway V1 (tables) and V2 (\~30 sample claims). Reviewed first version, then asked for changes.

\- My decisions: claim number CLM-MTR-SG-2026-000001 (6 digits, 4 digits = max 9,999/year too low),

&#x20; currency per market, DATETIME not TIMESTAMP, 9-status lifecycle incl. IN\_REPAIR and SETTLED.

\- Caught: AI invented its own statuses (OPEN, IN\_REVIEW...) and skipped repair/settlement. Document and message

&#x20; statuses did not match my async plan. Fixed before first run.

\- Rejected: DB triggers for append-only claim\_event (needed MySQL server flag). App only inserts/reads,

&#x20; production would grant INSERT, SELECT only.

\- Message direction: AI suggested dropping it. Kept two-way (brief says communicate with repairers), added RECEIVED for inbound.

\- Noticed: claim 27 is total loss, needs APPROVED -> SETTLED (no repair). Will add in Step 5.

\- Ran: Flyway applied V1 + V2 on a fresh DB, app started.



