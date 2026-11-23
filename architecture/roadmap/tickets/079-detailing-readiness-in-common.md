---
id: 079
title: Detailing Readiness in common
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [58]
---

## Question

Detailing T-0035, which moves Readiness into `common` as [Moving shared machinery into common](058-moving-shared-machinery-into-common.md) item 2 decides. Today `task`'s `Readiness.notReady` mixes the generic rule (every `depends-on` target done, a missing one counting as not done) with the Task rules (Group, callable, Blockers, Sets and Loops, inputs, overlapping outputs); "done" is not always a status (a Loop is done only once its instances are, `PlannedOrder.isDone`); `ReadModel.derived` turns the result into `blocked`, `ready` or `waiting`; the cycle check on write is `PlannedOrder.reaches`, called from `Planning.dependencyRefs`. Open: how "closed" is decided, what the generic part returns, how much of the cycle and ordering logic moves, where the class lives and what it is called, how a Tool hands its Documents in, and what the tests cover.

## Resolution

Grilled with the human on 2026-11-23. Amends [Moving shared machinery into common](058-moving-shared-machinery-into-common.md) (item 2: closing is a predicate, the per-type status sets are one way to build it). No new term, no ADR. A pure refactor.

1. **Closed is a predicate**: `common`'s Readiness takes `closed(node)`. A factory `byStatus(Map<type, Set<status>>)` builds it from closing statuses per type, for `roadmap` (a ticket in `resolved`, `out-of-scope` or `withdrawn`; a Map only once `reached`). `task` passes `PlannedOrder::isDone`, so the Loop rule stays in `task`.
2. **What it returns**: per node, its blocking targets that are not closed, in the order of its refs; a target that is not found is returned as the raw ref and counts as not closed. `ready(node)` means that list is empty. The words for the states stay with each Tool: `task` keeps `ready`, `waiting` and `blocked` and its message "depends on X, which is not done."; `roadmap` speaks of the frontier and of blocked tickets.
3. **The cycle check**: only `PlannedOrder.reaches` moves, as a check whether an edge from → to would close a cycle (a self-edge included); a node not found ends that path. `task`'s other write checks (the target is a Task, Set or Loop; no edge into a later Group) stay in `Planning`, and the Group-ranked topological order stays in `PlannedOrder`.
4. **Place and name**: `com.gft.tsbo.agenttools.common.usecase.Readiness`, beside `DocumentStore` and `StorePolicy`. `task`'s class keeps its rules and becomes `TaskReadiness`; it is package-private, so the rename changes no behaviour.
5. **No node type of its own**: `Readiness<T>` works over the caller's type (`Entry` in `task`) through functions: the blocking refs of a node and `closed`, with nodes looked up in a `Map<String, T>` by Document ID or Handle, as `TaskListContext.byIdOrHandle` already builds it. Nothing converts Documents into a shared record.
6. **Tests**: unit tests in `common` for readiness (all targets closed, one open, a missing target, a custom predicate, status sets per type with a Map closed only once `reached`) and for the cycle check (self-edge, direct, transitive, an edge that closes none, a missing node on the path). `task`'s tests pass unchanged; its CLI tests already pin the messages.
