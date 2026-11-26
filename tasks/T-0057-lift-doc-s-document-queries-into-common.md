---
id: T-01M8BABTGR35K0JABC4QH30206
handle: T-0057
type: task
title: Lift doc's document queries into common
status: open
revision: 3
created: 2026-11-26T06:58:21.863880200Z
updated: 2026-11-26T07:29:34.037144700Z
author: agent:meta
refs:
  - id: T-01M8BABJRMYEVB86YAHFDHCYW4
    rel: depends-on
    handle: T-0056
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: detail
    glob: architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md
  - name: queries-detail
    glob: architecture/roadmap/tickets/096-detailing-the-document-queries-in-common.md
  - name: queries
    glob: architecture/roadmap/tickets/017-document-queries.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: tools
    glob: tools/CLAUDE.md
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/usecase/Documents.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/Scope.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/DocumentQuery.java
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/Coverage.java
rework: 0
attempts: 0
blockers: []
order: 37.9921875
---
Lift `doc`'s document queries into `common`, as [Shared pieces for the roadmap store](architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md) item 11 decides (input `detail`; the item numbers below are its own) and [Detailing the document queries in common](architecture/roadmap/tickets/096-detailing-the-document-queries-in-common.md) details (input `queries-detail`, "096 item n" below), so that T-0038's `at-roadmap list` builds on them (093 item 12). It is a refactor: the behaviour of `doc` does not change.

## Scope

1. **Moved unchanged**:
   - `doc.usecase.Documents` (`find`, `list`, `show`, `reindex`, `filterHelp`, `typeNames`, `select`) becomes `common.usecase.Documents`.
   - `doc.domain.Scope`, `doc.domain.DocumentQuery` and `doc.domain.Coverage` become `common.domain.document.Scope`, `DocumentQuery` and `Coverage`. `Scope` keeps `DOC`, `SPEC`, `REVIEW`, `FRONTENDS`, `stored` and `writers` (096 item 2).

   Every user in `doc` imports them from `common`: `DocModule`, `Checks`, `DocumentGraph`, `DocumentPolicy`, `Drafts`, `Imports`, `Lifecycle`, `Reviews`, `Writes`. Members that only `doc` calls today become public where `doc` needs them across packages (`select` for `DocumentGraph`).
2. **The owner rule** (096 item 1): the package-private `Writes.owner(store, type)` becomes `public static String Scope.owner(TypeRegistry types, String type)`: the type's `x-owner`, else `at-doc`. `Writes.owner` is deleted; `Documents`, `Checks` and `Writes` call `Scope.owner(store.types(), type)`.
3. **Hidden statuses as a parameter** (096 item 3): today `DocumentQuery` hides `superseded` Documents unless `all` (its constant `SUPERSEDED`).
   - `new Documents(DocumentStore store, Clock clock, Set<String> hidden)`.
   - `DocumentQuery` gets the component `Set<String> hidden` right after `all`; `all` means the hidden statuses match too. The constant `SUPERSEDED` goes away.
   - `doc` holds the constant `DocModule.HIDDEN = Set.of("superseded")`, which `DocModule` passes to `Documents` (both call sites) and to `DocumentGraph`, which builds its own `Documents`. So `at-doc find`, `list` and `graph` behave as before.
   - The javadoc of `Filters.all` reads "whether Documents with a hidden status are included".
4. **Nothing else changes**: the contracts, the `x-cli-values` names (`doc-filter`, `spec-filter`, `review-filter`) and their resolution in `DocModule` stay in `doc`.

What to build on: `tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Documents.java` and `Writes.java`; the three domain classes with their tests `ScopeTest` and `QueryDomainTest` in `tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/domain/`; `TypeRegistry` and the filter primitives already in `common.domain.document` and `common.domain.filter`.

## Tests

Test-first (093 item 14, 096 item 4):
- `ScopeTest` and `QueryDomainTest` move to `common`'s `domain.document` test package with their classes; `RelativeLinksTest` stays in `doc`.
- A new case in `QueryDomainTest`: a `DocumentQuery` hiding `{withdrawn}` leaves a `withdrawn` Document out and shows it with `all`.
- No `DocumentsTest` in `common`. The CLI tests of `doc` (`find`, `list`, `show`, `graph`, `reindex`, `--covers`, `--grep`) stay unchanged and green. They are the proof of unchanged behaviour.

Name in the finish summary any test that had to change beyond its package, imports or the new constructor arguments, and why.

## History

- 2026-11-26T06:58:21.844708700Z r1 agent:meta — created
- 2026-11-26T06:58:24.662666400Z r2 agent:meta — moved before T-0038
- 2026-11-26T07:29:34.037144700Z r3 agent:meta — updated description, inputs
