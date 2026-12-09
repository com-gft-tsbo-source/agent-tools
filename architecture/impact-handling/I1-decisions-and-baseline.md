# I1 — Establish the architectural baseline and decisions

**Depends on:** I0 accepted and migrated.  
**Outcome:** An agreed Destination, architecture decisions, and a validated set of contracts for subsequent phases.  
**Status:** proposal; no repository modifications are authorized by this file.

## Purpose

Review the entire design discussion as a coherent change rather than implementing each successive idea literally. The earlier recommendation of separate Chained Impacts is superseded by a single causal Impact aggregate. The existing separation of Roadmap and Task stores is intentional, not an implementation defect; changing it requires revisiting ADR-0011. Use the post-I0 baseline and verify the isolated pin migration before settling the broader design. Establish which existing Roadmap work is complete, in flight or pending before choosing a cutover point.

## Concepts and objects

| Object/concept | Role |
|---|---|
| Map / Destination | Scope of deciding the architectural change; may be a new Map, subject to human approval. |
| Decision Ticket | A question whose answer settles one architecture trade-off. |
| ADR | Durable accepted architectural decision; existing approved ADRs are superseded, not edited. |
| Baseline | Identified repository revision, inventory of types, owner contracts, current lifecycle and dependency rules, tests and known gaps. |
| Work Item | Proposed non-persisted common scheduling view. |
| Relationship Graph | Proposed cross-owner read model, not an authority replacing the stores. |
| Shockwave / Impact / Impact Item | Proposed calculation, management aggregate and unit of assessment respectively. |

```mermaid
flowchart LR
    B["Current baseline"] --> Q["Decision Tickets"]
    M["Map"] --> Q
    Q --> A["Accepted ADRs"]
    A --> P["Phase specifications and Tasks"]
    P --> V["Acceptance tests"]
```

## Decisions to settle with the human

1. Is executable work classified independently of its purpose? Should all Errands and Research become Tasks, and prototype construction be distinct from evaluation? What is the semantic status of `detail`? Recommended: retain existing detail records initially.
2. How are human Tasks represented? Distinguish the execution mode from agent roles and human consultation. Preserve existing behavior of command, callable and Update Tasks.
3. Are cross-store blocking prerequisites permitted? Recommended only after effective-wait-cycle validation is available, with an explicit atomicity protocol. Consider a compatibility variant retaining Errands if this cost is disproportionate.
4. What relationship sources are authoritative, and what is the initial policy for unknown or implicit edges? Decide support boundaries for Documents, plain files, glob patterns, templates and future Facts.
5. How are before/after content states and removed edges captured without relying on git? Define supersession and logical target identities; preserve current owner write guarantees.
6. Agree on a complete Shockwave (no semantic pruning by default) and a single Impact aggregate with immutable calculations, stable unique target items, and append-only assessments. Decide how changes are associated with a causal process.
7. Define human authority, verification requirements, closure, stale assessments, limits and failure handling. Candidate membership alone must not silently invalidate work.
8. Settle the longer-term shared precondition view, validation context, content/change semantics, explicit pin renewal and run provenance. I0 format migration is already complete; behavioral enhancements are separate decisions.
9. Agree on the staged delivery order, dogfooding and migration policy. Establish how existing Roadmaps, Tasks and active claims coexist with the proposed change.

## Tools and skills

| Tool/skill | Responsibility |
|---|---|
| `at-roadmap` / wayfinder | Chart and settle the architectural questions; preserve scope and traceability. |
| `grilling` | Obtain and record human decisions at the correct decision level. |
| `domain-modeling` | Update vocabulary and propose durable ADRs under existing rules; do not duplicate every Ticket resolution. |
| `at-doc` / `at-spec` | Create/revise/submit ADRs and specs; human approves or supersedes under current contracts. |
| `at-task` | Derive implementation Tasks after decisions; retain the current Task List until a cutover is approved. |

## Work and deliverables

Inspect `types/`, `tools/*/src/main/resources/openapi.yaml`, relevant Java and tests, `CONTEXT.md`, accepted ADRs, Roadmap and current skills. Identify current support for cross-store `resolve`, task `awaits`, glob waits, pins, leases and graph commands. Confirm actual prompt-runner maturity. Reconcile TICKET-0116/0117/0120 and ADR-0010/0011 against their successors if any. Record exact baseline and build/test results or explicit constraints. Compare at least: current model unchanged; shared read graph only; full cross-store Work Item model; separate unified workflow store (not recommended unless justified).

Do not treat the phase names in this package as existing Map/Group handles. Derive an approved Roadmap, phase specs and Task List through the established process. If using a new Map, link decisions in earlier Maps and preserve old records; no automatic deletion or silent abandonment.

## Acceptance criteria

- Current implementation and target proposals are clearly distinguished; any disagreement with this package is documented.
- Human has approved the scope and the blocking architecture decisions needed for I2 and I3; remaining decisions are explicit Tickets or fog.
- Existing approved decisions are not changed without their normal successor procedure.
- Baseline tests and representative fixtures are identified, including an Errand, Research, prototype, Detail Ticket, Task with `awaits`, pinned review and a loop.
- All phases have a clear output contract and explicit readiness gate; no additional code work begins solely on the authority of this proposal.
