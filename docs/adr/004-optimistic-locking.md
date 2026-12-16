# ADR 004: Optimistic locking with a claim version

**Status:** Accepted

**Context.** Several adjusters can open the same claim. A change made on an old screen (e.g. settling after someone else raised the reserve) must not silently overwrite newer data.

**Decision.** `claim.version` (JPA `@Version`). The client sends the version it loaded with every change; a mismatch returns **409 Conflict** and nothing is saved. Status changes compare the version and save in one transaction. Reserves and payments do not change claim columns, so they bump the version explicitly with `UPDATE claim SET version = version + 1 WHERE id = ? AND version = ?`, which checks, bumps and row-locks the claim in one statement. The UI shows a "updated by someone else" banner with Reload and never retries automatically.

**Alternatives.**
- Pessimistic locks held while a screen is open: blocks other users, locks leak.
- Last write wins: simple, but loses changes in a financial system.
- Per-table versions: finer-grained, but a reserve change also changes what the status rules allow.

**Consequences.**
- No lost updates; conflicts are visible to the user.
- Any change to a claim makes other open screens stale, even if they edit a different section.
