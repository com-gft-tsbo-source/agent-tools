# I0 — Consolidate Reference and Preflight Pinning

**Depends on:** none; a limited human-approved migration contract is required before implementation.  
**Outcome:** One authoritative reference model for Document pins, a minimal Preflight Validation Record, a tested migration of existing Workspace objects, and unchanged observable Preflight/readiness behavior.  
**Scope:** First implementation increment, independent of the later shared Relationship Graph, Work Item redesign, Shockwaves and Impact Management.

## Purpose and boundary

The existing `preflight-pin.refs` and `preflight-pin.matches` duplicate information that belongs to the Document reference model. Move the version observations to qualified entries in `refs`. Keep Preflight itself, its lifecycle, the task-level validation checkpoint and the existing input declarations. This is a persistence/contract refactoring, not a change to the meaning of decisions, tasks, scheduling or approvals. The migration necessarily touches schema validation, owner resolution, renderers, CLI views and tests as well as file format. Do not introduce global dependencies, automatic impacts, new executable kinds, or a full change journal here.

The broader architecture decision phase is I1, after I0 has been accepted. I0 needs only its own narrow decisions: exact schema, reference ownership, identity and provenance, legacy conversion and compatibility contract. Use the existing Wayfinder/Grilling/Task workflow to approve these details; do not make I0 depend on I1.

## Baseline to verify

The targeted source inspection on 2026-12-08 found:

- `types/document.schema.json` defines `refs` with `id`, `rel`, optional `handle`, `name` and `revision`. `Pins.java` stamps/checks draft Document references and `reviews`; targets without `content-revision` currently allow pins only on `reviews`.
- `types/task.schema.json` defines tool-managed `preflight-pin: {revision, refs, matches}`. `PreflightPins.java` pins explicit `at-doc` ID inputs, recognized Document/roadmap glob matches, awaited Tickets and Detail Tickets naming the Task. Plain files, Task matches and other unsupported owners are not currently pinned by this resolver.
- The comparison uses `content-revision` for Documents and revision plus relevant History for Tickets. Existing stored values are revision watermarks, not necessarily content-revision numbers. For Tasks, the own-precondition check consults History. A changed Group's effective defaults/vars can send members back to draft.
- `next` and `start` send an open Execute Task with stale/missing pin back to draft; pending Quality Check is exempt. `preflight: none` and other current opt-out rules remain unchanged. `finishPreflight` currently resolves revisions at finish; own-Run ticket writes are ignored by stale checking and may advance pins on finish, but foreign changes must not be hidden. Do not expand that exception to `at-doc` in this phase without a separate approved behavior change.
- TICKET-0134, TICKET-0137, T-0091 and open TICKET-0141 describe the recent amendments; confirm successors. The T-0091 record notes that Detail Ticket withdrawal is actually a content change and triggers another Preflight, contrary to its initial description. Preserve tested behavior, not obsolete prose.

### Recheck against `70cad40` (2026-12-09)

The baseline above was taken at `c8990d7` (merge of PR #214). `main` has since moved to `70cad40` (P5 closed, PRs #215–#219: T-0106, T-0107, T-0108, T-0111, T-0109). The recheck found:

- **Unchanged**: `types/*.schema.json`, `Pins.java`, `PreflightPins.java`, `Preflight.java` and `PreflightPinCliTest.java`. The baseline above still holds; the I0 design needs no change.
- **Pending Quality Check** (T-0111): `update` refuses to remove the `quality-check` block of a Task whose Quality Check is pending, and `lint` reports a Task with stage `quality-check` but no block as an error. `ready` now also covers an `in-review`/`done` Task with a pending Quality Check (`CONTEXT.md`). The migration must leave `quality-check` blocks and stages untouched, and its inventory must list Tasks with a pending Quality Check, which are exempt from the pin check.
- **Optional Blocker answer** (T-0106): `blocker resolve` without `--answer` writes no `answer`. This does not touch the pins, but it is another tool write on a Task that must not affect the pin check or the checkpoint.
- **New open tickets for P6** from the P5 review: TICKET-0146 (answered Blockers in Prompts), TICKET-0147 (a Loop and its Group's defaults; it names P6 as "the next phase to touch at-task", which stops being true if I0 comes first) and the errand TICKET-0148 (U+FFFD from another clone; a resolved ticket is frozen). A migration that rewrites many Task files must not spread or "repair" such characters along the way; settle TICKET-0148 before the migration or exclude the affected files explicitly.
- **Phase position**: P5 is done; `T-0110 Detail P6` is in `draft`. Where I0 goes relative to P6 (and to TICKET-0141, which is assigned to P6) is part of the I0 decision gate.

The tickets that introduced the Preflight Pin and must be checked for `amends`: TICKET-0120 (item 9), TICKET-0129 (Detailing T-0071), TICKET-0134, TICKET-0137; others that mention it: TICKET-0121, -0122, -0125, -0132, -0143, -0145.

Inspect current `main`, schema extensions, `common` reference validation and indexing, `at-task` commands and rendering, owner resolution contracts and `PreflightPinCliTest.java` before implementation. Establish a reproducible pre-change test baseline.

## Concepts and objects

| Object/concept | Responsibility |
|---|---|
| Reference | Existing typed Document-to-Document relationship, with stable target ID and relation. |
| Reference Pin | Version observation attached to a reference; records its validation context and version comparison semantics. Existing ordinary `revision` pins remain meaningful. |
| Reference identity | Canonical key including source, target, relation and necessary qualifiers (e.g. input selection); parallel references must not be conflated. |
| Pin context | Distinguishes Preflight observations from ordinary authored/review pins, so renewal of one cannot certify another. Not a new Document. |
| Selection | Existing input declaration or implicit detail lookup, deterministically resolved by the owning tool. |
| Materialized Reference | Tool-managed reference representing a resolved prerequisite; carries explicit origin/provenance and cannot overwrite a manual reference. |
| Preflight Validation Record | Task-level successful Preflight checkpoint, with policy/schema version and optional real Run ID; no parallel target revision map. |
| Legacy Preflight Pin | Old representation, read only during migration/compatibility period. |

```mermaid
classDiagram
    class Document
    class Task
    class Reference {
        id
        rel
        name
        revision
        provenance
    }
    class PinObservation {
        context
        revision
        comparison
    }
    class Selection {
        key
        declaration
    }
    class PreflightValidation {
        revision
        policyVersion
        run
    }
    Document <|-- Task
    Document "1" *-- "0..*" Reference
    Reference --> Document : target
    Reference "1" *-- "0..*" PinObservation
    Task "1" *-- "0..*" Selection
    Selection "0..1" <-- "0..*" Reference : provenance
    Task "1" *-- "0..1" PreflightValidation
```

## Proposed representation

Prefer reusing `refs[].revision` for a single ordinary pin where its meaning is unambiguous. Where an existing authored or review pin coexists with a Preflight observation on the same semantic relationship, store a context-qualified observation on that reference (or a separately qualified reference if approved). Do not overload `revision` with two meanings, discard the older observation, or maintain a second registry of target revisions. The following shape illustrates the qualified-observation variant; choose exact field names and identity rules in the I0 decision gate.

```yaml
type: task
handle: T-0042
inputs:
  - name: specifications
    glob: docs/spec/*.md
refs:
  - id: TICKET-0139
    rel: awaits
    pins:
      preflight:
        revision: 3
        comparison: ticket-content-history
  - id: SPEC-0003
    rel: input
    provenance:
      owner: at-task
      selection: specifications
      kind: glob-match
    pins:
      preflight:
        revision: 5
        comparison: document-content-watermark
  - id: TICKET-0134
    rel: preflight-detail
    provenance:
      owner: at-task
      kind: detail-lookup
    pins:
      preflight:
        revision: 3
        comparison: ticket-content-history
  - id: T-0041
    rel: depends-on
preflight-validation:
  revision: 12
  policy: legacy-compatible-v1
```

Handles stand in for canonical Document IDs in examples. `pins.preflight` is a proposed representation **inside** `refs`, not a separate pin collection. The old ordinary `refs[].revision` is unaffected. A scheduling-only `depends-on` is intentionally unpinned here. Do not introduce new automatic pin coverage merely because a relationship exists. A `preflight-detail` relationship is descriptive/precondition-relevant, not a new wait edge. The existing Detail Ticket continues to name affected Tasks. The inverse reference must have clearly defined ownership and must not create artificial bidirectional propagation later.

### Selections and membership

- Retain `inputs` (including names, `min-status`, dynamic glob/Loop semantics, rendering and order) as declarations; `refs` are observations, not a second source of input configuration. Existing template rendering and readiness must not change.
- Distinguish an explicit ID input, glob match, awaited Ticket and implicit Detail lookup. Multiple selections can point at the same target; preserve distinct provenance even if a single stored observation covers several selections. The reference's ordinary `name` may be a Markdown link label; do not overload it as an unstable selection key without explicit rules.
- Compare the current resolved Document membership with the recorded Preflight materialization. A zero-match selection is distinguishable from a never-completed Preflight using the checkpoint and declarations; do not treat lack of generated refs as evidence of success by itself.
- Legacy `matches` is a union of recognized handles, not per-selection evidence. The migration must preserve its union-level invalidation semantics; do not reconstruct historically unknown per-selection membership from today's resolver. Where provenance cannot be recovered, keep a qualified legacy-union observation in `refs` until a genuine Preflight resolves it, or conservatively invalidate the checkpoint and require Preflight. Do not invent historical facts. In I0 compare union membership as today, not stricter per-selection membership unless separately approved.
- Ordinary files are still not Document pin targets. Preserve current coverage; future file/template fingerprints and effective configuration snapshots belong to I2/I7.

## Pin lifecycle and policies

```mermaid
flowchart LR
    A["Input declarations and existing refs"] --> B["Current prerequisite resolution"]
    B --> C["Preflight finish"]
    C --> D["Qualified pins in refs"]
    C --> E["Task validation checkpoint"]
    D --> F["Validate at next/start"]
    E --> F
    B --> F
    F --> G{"Stale or missing?"}
    G -->|Yes| H["Return to draft"]
    G -->|No| I["Execute if ready"]
```

Keep three independent meanings for each relation: blocking dependency, version pin/validation, and (later) propagation. I0 adds only pin eligibility/validation metadata as needed; it must not change existing scheduling or introduce an Impact policy. Generalize the `Pins.java` restriction for targets without a dedicated content revision narrowly enough to support existing Preflight observations on Tickets, without relaxing ordinary authored/review rules. Keep pin comparison mode explicit; do not convert the old revision watermark to a guessed content revision.

Preserve `next`, `start`, `finish`, quality-check handling, own-Run ticket advancement, group-update invalidation and human approval rules. Pin renewal is a tool-owned operation; ordinary edits or reindexing must not silently renew Preflight observations. Materialization and checkpoint update must commit together under the Task's existing optimistic revision/write protocol. Generated refs and pin refresh are administrative writes: avoid causing false task-content invalidation or resetting the checkpoint by their own writes. Preserve the actual origin of ordinary user-authored reference changes.

The current finish-time observation race and broad own-Run exception remain known limitations of this isolated refactor. Do not claim a stronger checked-version guarantee in I0. I2 introduces observed-version validation and shared change provenance; I7 hardens concurrency and expected-own-write acknowledgement. If a correctness defect must be addressed immediately, record it as a separately approved behavior change with its own tests.

## Tools and implementation responsibilities

| Component | Required work |
|---|---|
| `types/document.schema.json` / type registry | Define compatible qualified pin and generated-reference metadata, allowed relation kinds, targets and identity/uniqueness rules. |
| `types/task.schema.json` | Replace target maps with `preflight-validation` or equivalent checkpoint; support legacy reads during migration; keep `preflight` configuration separate. |
| `common` / `Pins.java` / reference validators | Resolve canonical target IDs and comparison policies; validate pin context eligibility; preserve ordinary ref stamping, pin syntax, named links, and review semantics. No global graph required. |
| `at-task` / `PreflightPins.java` | Refactor pin capture, comparison and advancement; reconcile generated references; preserve selection union semantics, current state transitions and tool ownership. |
| `at-doc` / `at-roadmap` / `at-review` | Ensure shared validation and owner resolution remain compatible; no semantic reclassification or extra write authority. |
| `at-template` / prompts / views | Keep inputs and Preflight output contracts; expose new pin representation or derived legacy view where required. Verify rendering, lint and graph commands. |
| Migration command or owner-supported migration procedure | Dry run, conversion report, backed-up/recoverable write, idempotency, reindex and validation. Choose exact CLI in I0. |

Update relevant OpenAPI/CLI docs, schema fixtures, test cases and glossary where necessary. If existing CLI consumers depend on `preflight-pin`, retain a temporary *derived* legacy view; never keep two writable pin stores. Avoid unnecessary schema churn for approved historical Documents.

## Migration protocol

1. Inventory Workspace documents, Tasks with/without pins, active leases, pinned Review Reports and manual refs. Save a recoverable baseline and run legacy tests. Agree a cutover boundary and quiesce active writes/claims under existing rules.
2. Dry run: map every legacy handle to canonical ID, map `refs` values to equivalent Preflight observations, map matches to materialized membership with known provenance only, carry the original Task checkpoint. Report missing/ambiguous targets, duplicated refs and unsupported legacy cases. Do not use current target versions to replace historical pins.
3. For entries that cannot be mapped faithfully, preserve the old evidence and explicitly require a fresh Preflight before Execute (or refuse migration until repaired). Never upgrade a stale or missing pin to current. Do not reopen completed Tasks or alter frozen decisions simply to normalize formatting; use compatible read support or approved administrative migration that preserves history and approval invariants.
4. Commit through owner-supported operations with revision checks. Account for the migration's own revision changes without masking any previously stale Task History; preserve pin age and meaning. If ordinary and Preflight pins refer to the same target, retain both contexts. Update indexes and derived views. Do not rewrite unrelated object contents.
5. Re-run conversion; it must be idempotent. Verify every migrated Task against its legacy readiness/staleness result on the same baseline. Rollback or resume safely on failure. Remove legacy persisted fields only after verification and approved compatibility cutover.

## Acceptance criteria

1. `refs` is the sole persistent registry of Preflight target observations; no parallel target map or separate glob-match list remains in migrated records. The Task-level checkpoint remains separate.
2. All existing Preflight pin tests pass or are ported to equivalent assertions; on the same fixture the old and new implementations agree on stale/valid and state transitions (except explicit conservative migration cases documented in the report).
3. Explicit ID inputs, overlapping globs, new/vanished union matches, awaited Tickets, new/changed/withdrawn Detail Tickets, missing refs, absent pin and irrelevant lifecycle/label changes are covered. Plain files and unsupported Task matches remain outside existing pin coverage.
4. Own-Run ticket writes and mixed own/foreign changes retain current behavior; ordinary Document content-revision and review pins remain correct. Independent pin contexts do not overwrite each other.
5. Manual refs and generated refs are distinguishable; rendering, named links, dependency scheduling, review and quality check, preflight opt-out, Group invalidation and owner contracts remain compatible.
6. Migration preserves stale historical observations, stable IDs, frozen approvals and histories; no fabricated checked revision or implicit pin renewal. Interrupted migration is recoverable and repeatable without duplicate refs.
7. Reference materialization/checkpoint updates are atomic at the Task owner boundary and concurrent foreign Task writes fail existing optimistic checks. No global graph, Work Item redesign or Impact tool is required for I0 acceptance.
8. Record exact implementation baseline, test results, compatibility limits and remaining TOCTOU/run-provenance gaps. Human accepts I0 before I1 starts.

## Source references to recheck

- [Document schema](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/types/document.schema.json), [Task schema](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/types/task.schema.json)
- [Pins.java](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/document/Pins.java), [PreflightPins.java](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/PreflightPins.java), [Preflight.java](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/tools/task/src/main/java/com/gft/tsbo/agenttools/task/domain/Preflight.java), [Transitions.java](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Transitions.java), [PreflightPinCliTest.java](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/tools/task/src/test/java/com/gft/tsbo/agenttools/task/PreflightPinCliTest.java)
- [TICKET-0134](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/roadmap/ticket/TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md), [TICKET-0137](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md), [T-0091](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/tasks/T-0091-extend-the-preflight-pin-by-detail-ticke.md), [TICKET-0141](https://github.com/com-gft-tsbo-source/agent-tools/blob/main/roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md)
