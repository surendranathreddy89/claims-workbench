# ADR 005: Reserve rows are snapshots, not deltas

**Status:** Accepted

**Context.** Outstanding liability must be correct and auditable. A reserve can be set, raised, lowered or released, and payments reduce it.

**Decision.** Each `reserve` row stores the **new outstanding amount** for one claim and category (INDEMNITY or EXPENSE). Rows are insert-only. Current outstanding = the latest row per (claim, category) by `created_at DESC, id DESC`. Paid = sum of `payment` rows per category. Incurred = paid + outstanding. Recording a payment inserts a new, lower reserve row in the same transaction (never below 0).

**Alternatives.**
- Delta rows (sum of changes): one wrong or duplicated row corrupts every later total.
- A single `current_reserve` column updated in place: fast, but loses history (an audit table would be needed anyway).

**Consequences.**
- Full history; the current value is one row lookup, and a wrong row affects only itself.
- Rows must never be summed. The list query uses `ROW_NUMBER()` per (claim, category) for the whole page in one query.
- Every payment must write its matching reserve row, or the amount would be counted as both paid and outstanding.
- The policy coverage limit is checked against incurred after the change (paid + new outstanding), not outstanding alone; payments leave incurred unchanged. No reserve or payment rows are added to SETTLED, CLOSED or REJECTED claims.
