---
id: 058
title: Moving shared machinery into common
labels: [wayfinder:grilling]
status: open
blocked_by: [47]
---

## Question

[The Build Roadmap as Documents](047-the-build-roadmap-as-documents.md) (item 3) has the `roadmap` Tool reuse what `task` and `doc` already do, without importing their code ([ADR 0006](../../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)). What exactly moves into `common`, behind which ports, and in what order, so that `task` and `doc` keep passing their tests at every step?

Candidates: the generic Document store (files, index, revisions, Handles, refs, `lint` of refs), derived states and readiness (`Readiness`, `ReadModel.derived`, dependency checks), Run and Lease (`start`, `release`, `recover`), the graph (`GraphStyles` is already there) and cross-store reference resolution through contracts (047, item 7). To settle as well: whether the one Handle namespace per Workspace needs a shared registry of prefixes across stores, and how `lint` in one store checks a Handle of another.
