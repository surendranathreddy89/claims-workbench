\# AI Working Journal — ProtectYou Claims Workbench



\*\*Candidate:\*\* Surendranath Reddy

\*\*AI tools used:\*\* Claude chat (planning, design questions, reviewing AI output); Claude Code CLI (code generation, step by step, manual approval mode)

\*\*Build started:\*\* 16 Dec, 15:00 IST

\*\*Build finished:\*\*  16 Dec, 18:55 IST 	

\*\*Total build time:\*\*  about 4 hours (15:00–18:55)



\## How I used AI

I used Claude chat to plan and to question design choices, and Claude Code in manual mode to generate code one

step at a time. I made the stack, business rule and scope decisions, reviewed every change before approving it,

ran and tested each step myself with curl and the browser, and committed after each step.



\## Legend

\- \*\*Accepted\*\* — used as-is after verification

\- \*\*Modified\*\* — used with changes I made

\- \*\*Rejected\*\* — discarded, did it differently



\---



\## Entries





\### Entry 0 — 16 Dec, 15:00 — Planning and stack decisions

\- \*\*Asked AI:\*\* break down the brief into a step by step plan and suggest a stack.

\- \*\*AI suggested:\*\* modular monolith, PostgreSQL + Flyway, React + TypeScript + TanStack Query, Java 21.

\- \*\*Decision:\*\* Modified

&#x20; - Java 21 → \*\*Java 17\*\*: LTS version I work with, supported by Spring Boot 3.

&#x20; - PostgreSQL → \*\*MySQL 8\*\*: database I am most familiar with; InnoDB gives transactions and row locking, enough for this design. 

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





\### Entry 4 — 16 Dec, 16:53–17:10 — Entities and repositories

\- Asked AI for JPA entities + repositories. My rules: enums as STRING, LocalDate/Instant (UTC), @Version on Claim,

&#x20; no EAGER/OneToMany, claim\_event and payment insert/read only, no Lombok.

\- AI extended append-only to Reserve too (a reserve change is a new row). Accepted: keeps full reserve history.

\- ClaimEvent, Payment, Reserve are @Immutable + AppendOnlyRepository (save/findById only), so history can't be edited in code.

\- Market enum carries its currency. Claim type must equal policy product (agreed).

\- Noted: Claim.setStatus does not enforce the status flow yet. Will replace with a checked transition in Step 5.

\- Before building exposure, I asked whether reserve rows are snapshots ("set to") or changes ("changed by").

&#x20; AI confirmed snapshots. My original plan (sum reserves - payments) would have shown claim 7 outstanding as

&#x20; 2,995,000 instead of 895,000. Decision: outstanding = latest INDEMNITY + latest EXPENSE reserve,

&#x20; paid = sum of payments, incurred = paid + outstanding. Recording a payment must also write a lower reserve

&#x20; row in the same transaction.

\- Ran: app started with ddl-auto=validate, 8 repositories found, no schema validation errors. Entities match V1.







\### Entry 5 — 16 Dec, 17:14–17:26 — Claims list and detail API

\- Asked AI for list (paging, filters, assignee=me via header) and detail APIs, with my exposure rule

&#x20; (latest reserve snapshot per category, paid = sum of payments, incurred = paid + outstanding).

\- AI calculates exposure for the whole page in one SQL query (no N+1), JdbcTemplate for the aggregate,

&#x20; JPA for normal reads. Filters use bound parameters (safe from SQL injection).

\- AI added: own PageResponse (stable JSON), UTC Clock bean (testable daysOpen), ProblemDetails for all errors,

&#x20; BigDecimal as plain (no 4.2E+8 for IDR), unassigned filter, page size max 100, unit tests.

\- AI's first version didn't compile (variable name used twice). Caught by the build, AI fixed it.

\- Verified myself with curl: URGENT first (30, 11, 5), claim 7 = 895,000 / 400,000 / 1,295,000,

&#x20; adj-001 has 8 claims, closed claims stop daysOpen at close date, 400 without header, 404 for unknown claim.

\- Found: error messages too vague ("Validation failure" for size=500, "Failed to convert" for bad status).

&#x20; Will improve in error handling step.

\- Gap: payment has no category, expense paid always 0. \[Decision: V3 migration / known gap]



\### Entry 6 — 16 Dec, 17:32–\[end] — Payment category (V3 migration)

\- Gap from Entry 5: payment had no category, so expense paid was always 0.

\- Added V3 migration instead of editing V1/V2 (already applied, Flyway would fail on checksum).

\- Safe column add: NOT NULL with temporary default INDEMNITY for existing rows, then default dropped,

&#x20; so the app must always state the category.

\- V3 adds sample expense payments (assessor fee, loss adjuster, legal opinion) with matching lower reserve rows.

\- Exposure query sums paid per category in the same single query (still no N+1).

\- Verified: Flyway applied V3 on existing DB. Claim 21 incurred stayed 2,460,000 before and after

&#x20; (35,000 moved from outstanding to paid), which is correct. Claim 24 (rejected) shows 5,000,000 legal

&#x20; expense, 0 indemnity. Claim 7 unchanged. Tests pass.

\- Noted: demo data lives in migrations (V2, V3), so it would run in production too. Should move to a

&#x20; dev-only seed location later.





\### Entry 7 — 16 Dec, 17:47–17:51 — Status changes

\- My rules in prompt: 12 allowed transitions incl. APPROVED -> SETTLED for total loss (claim 27, noticed in Entry 3).

&#x20; Reason required for REJECTED, REOPENED, AWAITING\_INFO (my decision: these need an explanation for audit).

\- Rules in a plain Java class (no Spring), unmodifiable. Replaced public Claim.setStatus with changeStatus,

&#x20; so no code path can skip the rules (planned in Entry 4).

\- Status update + claim\_event in one transaction. 400 missing reason, 422 not allowed, 409 stale version.

&#x20; allowedTransitions in claim detail also says which targets need a reason, so the UI can show a reason field.

\- 42 tests incl. all 81 status pairs checked against the table.

\- Verified with curl: 400 REJECTED without reason, 422 UNDER\_REVIEW -> CLOSED (lists allowed targets),

&#x20; 200 AWAITING\_INFO version 0 -> 1, 409 when reusing old version 0, claim 27 APPROVED -> SETTLED works.

\- Found by testing: claim 27 went to SETTLED with 1,180,000 outstanding and 0 paid. A claim should not be

&#x20; settled before it is paid. Adding rule: SETTLED/CLOSED only when outstanding = 0 (next step).



\### Entry 8 — 16 Dec, 17:55–18:06 — Reserves, payments, timeline, clearer errors

\- Reserve adjust: new snapshot row, reason required, 422 if outstanding would exceed policy coverage limit,

&#x20; bumps claim version so other adjusters get 409.

\- Payment: in one transaction inserts payment + new lower reserve row + events, 422 if more than outstanding.

\- My rule from Entry 7 finding: SETTLED/CLOSED only when total outstanding = 0. allowedTransitions now shows

&#x20; SETTLED with a blockedReason, so the UI can explain why.

\- Timeline API newest first. Clearer 400 messages (size range, allowed enum values). 80 tests.

\- Verified with curl: claim 27 settle refused (422) with 1,180,000 outstanding, paid 1,180,000 -> outstanding 0,

&#x20; then SETTLED worked. size=500 now says "size must be between 1 and 100".



\### Entry 9 — 16 Dec, 18:08–18:19 — Frontend: caseload and claim detail

\- React (JavaScript) + Vite + TanStack Query + MUI. All API calls in one client file (claimsApi.js), adjuster

&#x20; picker in top bar sends X-Adjuster-Id.

\- Caseload: filters in URL (bookmarkable, survives refresh), skeleton/error/empty states, red badge over 30 days.

\- Money shown with currency code (SGD 8,450.00), not symbol, because SGD and HKD would both show "$".

\- Data freshness: data reused for 30s, 4xx not retried, network/5xx retried twice (saw retries in Vite log

&#x20; when backend was down).

\- Verified in browser: URGENT first, currency codes per market, claim detail exposure matches API.

\- Found: settled claims still show red ageing badge. Distracts the adjuster from active work.

&#x20; Fixing in next step: red badge only for active statuses.





\### Entry 10 — 16 Dec, 18:20–\[end] — Frontend: actions, conflict banner, timeline

\- Status buttons come only from allowedTransitions in the API (no rules copied to frontend). Reason field shown

&#x20; when required; blocked targets disabled with the reason as tooltip (e.g. settle with money outstanding).

\- Reserve and payment forms. Every change sends the loaded version; on success claim, timeline and caseload refresh.

\- 409 -> banner "updated by someone else" + Reload, no auto retry. 422/400 -> server message under the form.

\- Timeline newest first. Caseload: red ageing badge only for active claims (my finding from Entry 9).

\- Frontend test (Vitest + RTL + MSW): 409 shows banner, exactly one request sent with version 3, buttons disabled.

\- Verified in browser: \[claim 27 settle blocked then enabled after payment / two-tab conflict banner / grey badge]



\### Entry 11 — 16 Dec, 18:37–18:55 — README, ADRs and final business rules

\- AI drafted README (run steps, architecture diagram, API table, exposure worked example, failure handling,

&#x20; known gaps) and 5 ADRs. I reviewed and reworded parts to match my own reasoning.

\- Added two business rules: reserves and payments are rejected (422) on SETTLED, CLOSED and REJECTED claims,

&#x20; and the UI hides those forms with the reason. Coverage limit is checked against incurred (paid + outstanding),

&#x20; because money already paid also uses up the policy limit.

\- Rules in a plain Java class like the status rules. 101 backend tests, 2 frontend tests.

\- Verified with curl: reserve on closed claim 1 -> 422; claim 2 over limit by SGD 450 -> 422 with message

&#x20; showing paid + outstanding vs limit; exactly at limit -> 200.





small UI changes, frontend only, no backend change:

1\. in caseload table and claim detail, show market as full country name with code,

&#x20;  e.g. "Philippines (PH)", "Singapore (SG)", "Hong Kong (HK)", "Malaysia (MY)", "Thailand (TH)", "Indonesia (ID)".

&#x20;  also use full names in the market filter dropdown.

2\. caseload table: add Paid column. order money columns as Paid, Outstanding, Incurred so paid + outstanding = incurred

&#x20;  reads left to right. add header tooltips: Paid = "Already paid out", Outstanding = "Still expected to pay",

&#x20;  Incurred = "Total expected cost (paid + outstanding)".

keep currency code next to amounts as it is. update the frontend test if needed.



\## Reflection

\- \*\*Where AI sped me up:\*\* project setup, Flyway migrations with realistic seed data, entities, tests and React

&#x20; boilerplate. Writing all of this by hand would have taken well over the time limit.

\- \*\*Where AI slowed me down or misled me:\*\* it invented its own status list, added DB triggers that needed a

&#x20; MySQL server setting, wrote code that didn't compile once, and its first exposure plan (sum of reserves)

&#x20; would have shown claim 7 about 3x too high. Each needed me to stop, check and redirect.

\- \*\*Patterns in AI mistakes:\*\* when my prompt didn't specify a business rule, it filled the gap with its own

&#x20; assumption (statuses, triggers). It also tended to do more than asked unless I said not to.

\- \*\*What I caught by testing, not reading:\*\* a claim could be SETTLED with money still outstanding, and finished

&#x20; claims showed red "urgent" badges. Running the app found problems that code review alone missed.

\- \*\*How I'd use AI differently next time:\*\* give the business rules (status flow, exposure formula, what

&#x20; "settled" means) up front, instead of correcting them after the first version.

\- \*\*Overall impact on quality:\*\* faster delivery with good quality, but only because every step was reviewed and

&#x20; run. Accepting output without checking would have shipped wrong financial numbers.

