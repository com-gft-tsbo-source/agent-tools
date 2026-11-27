---
id: TICKET-01M8EGSPYGTBQVVMB4D8K35MP8
handle: TICKET-0096
type: ticket
title: Detailing the document queries in common
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGHDJZVDS35EZ039E8
    rel: depends-on
    handle: TICKET-0093
  - id: TICKET-01M8EGSPYGHDJZVDS35EZ039E8
    rel: amends
    handle: TICKET-0093
kind: grilling
gist: 'T-0057: `Writes.owner` moves into `common` as `Scope.owner`; `Scope` moves
  unchanged with `doc`''s Executables; the statuses hidden without `--all` are a constructor
  parameter of `Documents`, `doc` passing `{superseded}`.'
resolved: 2026-11-27T12:48:31.627411800Z
---
# Detailing the document queries in common

## Question

Detailing T-0057 against the code. [Shared pieces for the roadmap store](TICKET-0093-shared-pieces-for-the-roadmap-store.md) item 11 moves `doc`'s `Documents`, `Scope`, `DocumentQuery` and `Coverage` into `common`, with only imports and construction changing in `doc`. But `Documents.show` and its `--type` check call `Writes.owner(store, type)`, a package-private helper of `doc.usecase` (`store.types().owner(type).orElse(Scope.DOC.executable())`), which `common` may not import. `Scope` carries `doc`'s Executables (`DOC`, `SPEC`, `REVIEW`, `FRONTENDS`, `stored`, `writers`). `DocumentQuery` hides its constant `SUPERSEDED`. Open: where the owner rule goes, whether `Scope` moves as it is, how the hidden statuses are passed, and which tests `common` gets.

## Resolution

Grilled with the human on 2026-11-26. Amends [Shared pieces for the roadmap store](TICKET-0093-shared-pieces-for-the-roadmap-store.md) item 11. No new term, no ADR.

1. **The owner rule moves into `Scope`**: `Writes.owner` becomes `public static String Scope.owner(TypeRegistry types, String type)` in `common.domain.document`: the type's `x-owner`, else `at-doc`. Both classes are in `domain`, so the dependency rule holds. `Writes.owner` is deleted; `Documents`, `Checks` and `Writes` call `Scope.owner(store.types(), type)`. Making it a static of `common.usecase.Documents`, or a private copy in `Documents` beside the one in `Writes`, was rejected.
2. **`Scope` moves unchanged**: with `DOC`, `SPEC`, `REVIEW`, `FRONTENDS`, `stored` and `writers`. `common` knowing the doc store's Executables is accepted: `at-roadmap`'s refusals must name them too (`new Scope("at-roadmap", Set.of("map", "ticket"))` refuses `list --type spec` with "Use at-spec list, or at-doc list --type spec."). Splitting it into a generic record with the Frontends injected from `doc` was rejected as more than a move.
3. **The hidden statuses**:
   - `new Documents(DocumentStore store, Clock clock, Set<String> hidden)`.
   - `DocumentQuery` gets the component `Set<String> hidden` right after `all`; `all` means the hidden statuses match too. The constant `SUPERSEDED` goes away.
   - `doc` holds one constant, `DocModule.HIDDEN = Set.of("superseded")`, which `DocModule` passes to `Documents` and to `DocumentGraph`, which builds its own `Documents`.
   - The javadoc of `Filters.all` reads "whether Documents with a hidden status are included".
4. **Tests**: `ScopeTest` and `QueryDomainTest` move to `common`'s `domain.document` test package; `RelativeLinksTest` stays in `doc`. `QueryDomainTest` gets one new case: a `DocumentQuery` hiding `{withdrawn}` leaves a `withdrawn` Document out, and shows it with `all`. No `DocumentsTest` in `common`: the CLI tests of `doc` stay unchanged and cover `Documents`, and T-0038's `list` test covers the hidden set through it.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/096-detailing-the-document-queries-in-common.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.627411800Z r1 agent:author — imported
