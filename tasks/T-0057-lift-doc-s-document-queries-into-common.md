---
id: T-01M8BABTGR35K0JABC4QH30206
handle: T-0057
type: task
title: Lift doc's document queries into common
status: open
revision: 2
created: 2026-11-26T06:58:21.863880200Z
updated: 2026-11-26T06:58:24.665666000Z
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
Lift `doc`'s document queries into `common`, as [Shared pieces for the roadmap store](architecture/roadmap/tickets/093-shared-pieces-for-the-roadmap-store.md) item 11 decides (input `detail`; the item numbers below are its own), so that T-0038's `at-roadmap list` builds on them (item 12). It is a refactor: the behaviour of `doc` does not change.

## Scope

1. **Moved unchanged**:
   - `doc.usecase.Documents` (`find`, `list`, `show`, `reindex`, `filterHelp`, `typeNames`, `select`) becomes `common.usecase.Documents`.
   - `doc.domain.Scope`, `doc.domain.DocumentQuery` and `doc.domain.Coverage` become `common.domain.document.Scope`, `DocumentQuery` and `Coverage`.

   Every user in `doc` imports them from `common`: `DocModule`, `Checks`, `DocumentGraph`, `DocumentPolicy`, `Drafts`, `Imports`, `Lifecycle`, `Reviews`, `Writes`. Members that only `doc` calls today become public where `doc` needs them across packages.
2. **Hidden statuses as a parameter**: today `DocumentQuery` hides `superseded` Documents unless `all` (its constant `SUPERSEDED`). The set of statuses hidden without `--all` becomes a constructor parameter of `Documents`, passed on to `DocumentQuery`. `doc` passes `{superseded}`, so `at-doc find` and `list` behave as before.
3. **Nothing else changes**: the contracts, the `x-cli-values` names (`doc-filter`, `spec-filter`, `review-filter`) and their resolution in `DocModule` stay in `doc`.

What to build on: `tools/doc/src/main/java/com/gft/tsbo/agenttools/doc/usecase/Documents.java`; the three domain classes with their tests `ScopeTest` and `QueryDomainTest` in `tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/domain/`; the filter primitives already in `common.domain.filter`.

## Tests

Test-first (item 14):
- `ScopeTest` and `QueryDomainTest` move to `common` with their classes.
- A new case in `QueryDomainTest`: a `DocumentQuery` with another hidden set (e.g. `{withdrawn}`) hides those statuses and shows them with `all`.
- The CLI tests of `doc` (`find`, `list`, `show`, `graph`, `reindex`, `--covers`, `--grep`) stay unchanged and green. They are the proof of unchanged behaviour.

Name in the finish summary any test that had to change beyond its package or imports, and why.

## History

- 2026-11-26T06:58:21.844708700Z r1 agent:meta — created
- 2026-11-26T06:58:24.662666400Z r2 agent:meta — moved before T-0038
