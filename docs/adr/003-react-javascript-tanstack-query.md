# ADR 003: React with JavaScript, TanStack Query and MUI

**Status:** Accepted

**Context.** The workbench is a data-heavy internal tool: filtered tables, detail views and forms that change server data. Most state is server state (claims, exposure, timeline); very little is purely local UI state.

**Decision.** React + Vite in plain JavaScript (no TypeScript). TanStack Query for all server state (caching, refetch, invalidation after changes); no global client store. MUI for components. All HTTP calls live in `src/api/claimsApi.js` and throw `ApiError` with the ProblemDetail body; components never call `fetch`. Filters live in the URL query.

**Alternatives.**
- TypeScript: type safety on API shapes, but more setup for a short assignment; the backend records are the typed contract.
- Redux / Zustand: needed for complex client state, which this app does not have.
- Hand-written `useEffect` fetching: no cache, no deduplication, easy to get race conditions wrong.

**Consequences.**
- Little code for loading, error, retry and refresh behaviour.
- API shape mistakes are only caught by tests and at runtime; adding TypeScript or generated types from OpenAPI is a possible next step.
