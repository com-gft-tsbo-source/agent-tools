# I3 — Separate decision semantics from work execution

**Depends on:** I1, I2.  
**Outcome:** Decision Tickets and executable Tasks have distinct semantics, but share effective prerequisite and scheduling infrastructure. Existing histories remain accessible.  
**Decision gate:** The human must approve a successor to ADR-0011 before permitting cross-store blocking edges.

## Concepts and objects

| Object | Purpose |
|---|---|
| Map | Decision scope, Destination, fog, frontier and historical resolutions. |
| Decision Ticket | A question requiring a decision, not a generic executable job. Retains its question, resolution, gist, claim and history. |
| Detail Ticket | Existing non-schedulable record of shared detailing; retain initially. Reconsider a separate Decision Record only if useful. |
| Task | Executable work with inputs, outputs, execution mode, prerequisites and applicable Preflight/Review. |
| Group / Set / Loop | Existing organization, deterministic generation and iteration mechanisms. |
| Work Item | Non-persisted scheduling interface for applicable Tasks, Tickets and executable entries. Not a new Document type. |
| Effective Wait Graph | Directed blocking prerequisites, including implicit gates where their producer/semantics are known. |
| Execution mode | Agent, human or command; exact representation agreed in I1, not redundant with role/command. |
| Purpose | Decision support or implementation; metadata, not a distinct scheduler or lifecycle. |

```mermaid
flowchart TD
    M["Map"]
    D["Decision Ticket"] -->|part-of| M
    D -->|requires completed evidence| R["Research Task"]
    D -->|requires artefact| P["Prototype Task"]
    D -->|requires prerequisite| E["Human/agent Errand Task"]
    I["Implementation Task"] -->|requires decision| D
    R -->|group| G["Group"]
    P -->|group| G
    E -->|group| G
    I -->|group| G
    N["Research Note"] -->|derives-from| R
    A["ADR"] -->|derives-from| D
    I -->|input| A
    P -->|outputs| F["Prototype file"]
```

Arrows for prerequisites point from dependent to prerequisite. The proposed cross-store edges are not currently permitted by ADR-0011.

## Reclassification

| Existing kind | Target model | Migration rule |
|---|---|---|
| `grilling` | Decision Ticket | Retain identity/history. |
| `errand` | Task with matching execution mode | New Task only where open or needed for continued work; preserve old ticket as historical/migration record. |
| `research` | Research Task producing Research Note or factual output | Separate consuming decision if one exists. Already resolved Research records stay readable. |
| `prototype` | Construction Task and evaluation Decision Ticket where required | Preserve live iterative prototyping with explicit steps; avoid needless splitting of trivial discussion-only artifacts. |
| `detail` | Retain non-frontier Detail Ticket | No semantic migration until separately approved. |

Illustrative Task additions:

```yaml
purpose: decision-support
execution-mode: human
```

An agent Task consulting a human remains an agent Task. A human Task needs an explicit completion protocol and output checks; no fake Agent Run or AI impersonation. Retain `command`, `callable`, `update`, iteration and review behavior; avoid forcing expensive stages on simple preparatory work without a human-approved policy.

## Effective Wait Graph

Use the normalized I2 model, but include only actual blocking edges. Model Ticket-to-Ticket/Map waits, Map completion gates, Task-to-Task/Set/Loop waits, new Ticket-to-Task requirements, existing `awaits`, matching unresolved Ticket input globs, open Blocker references when they impose a specific wait, and known producers of required artifacts if the contract makes them prerequisites. Model dynamic loop expansion and new glob matches. Disabled Groups, external resources and human approvals are readiness reasons, not invented graph edges.

```mermaid
flowchart LR
    D["Decision Ticket"] -->|requires research| R["Research Task"]
    R -->|requires implementation| T["Implementation Task"]
    T -->|awaits decision| D
```

The cycle above must be refused or reported and quarantined before any affected work is handed out. Merely renaming an edge `awaits` or `input` does not remove its blocking semantics.

## Tools and implementation

- `common`: effective wait derivation, cycle detection, readiness explanations, snapshot-aware validation and a shared write coordination protocol. Use one validated graph transaction or equivalent lock/serialization for concurrent dependency-changing writes. Individual Document revision checks do not protect global acyclicity.
- `at-task`: human execution and completion, purpose classification, compatible `awaits` handling, readiness checks; preserve default Group, I0 reference-native Preflight pins and the validation checkpoint, existing output contracts and redo/review semantics.
- `at-roadmap`: permit approved cross-store prerequisite types, check readiness and Map completion, keep claims and decision authority, preserve `frontier` semantics and `reach` as human-only. Detail records remain outside frontier.
- `at-doc`: ensure Research Notes may derive from a Research Task; preserve old references and document provenance.
- `at-template`: render Task prompts for decision-support work and Decision Ticket prompts where applicable.
- Adapted `wayfinder` and tracker contract: minimally update creation, wiring, `next`, research/prototype/errand hand-offs and reporting in this same phase; do not leave skills creating unsupported ticket kinds. Full impact workflow is I6.
- `at-prompt-runner`: define expected unified `next` read contract now; implement only when runner is available (I7). Until then, document manual owner commands and ordering.

Preserve two-phase Blocker triage: global stop until human triage, then only affected work waits. Ensure prerequisite Tasks for a blocked decision can run after triage and are not themselves blocked by that decision. Preserve local `next` for each owner; cross-owner next must find ready prerequisite work of an urgent decision before unrelated work, and return human actions without claiming them. Explicitly decide whether disabled Groups or future decision-support work affect Map reach.

## Migration

Inventory open and resolved kinds, active claims, incoming/outgoing references and current input globs. Rehearse on a copy or fixture. Migrate open work with stable old-to-new identity mappings; rewire dependencies atomically, prevent double scheduling, keep old resolutions and histories and do not repurpose ULIDs. Existing closed tickets remain queryable. An old Errand may be withdrawn or retired only by an accepted owner transition; preserve traceability. Keep compatibility readers for old schemas until the migration is verified. Quiesce active claims during cutover or explicitly release and recover them. Do not mix migration with unrelated changes to historical artifacts.

## Acceptance criteria

1. Agent, command and human Tasks can each support a decision with appropriate input/output verification; no human decisions are made by an agent on behalf of the human.
2. A decision waits on research/prototype/errand Tasks; an implementation Task waits on that decision; unrelated ready work still proceeds after triage.
3. Cross-owner cycles, concurrent writes creating a cycle jointly, and cycles introduced by dynamic dependencies are prevented or safely quarantined.
4. Map reach, loop completion, disabled Groups, callable Tasks and Preflight/Review behavior remain correct.
5. Existing resolved Roadmap history and pinned references remain intelligible; migration is idempotent and recoverable; no duplicate execution.
6. Existing Wayfinder/Grilling sessions operate with the revised tracker contract. A compatibility fallback remains documented if I1 rejects the full semantic refactor.

## Pinning under the revised Work model

When a Research or Errand Ticket becomes a Task, transfer only semantically equivalent reference observations. A changed target identity or changed relation meaning is not the same validated prerequisite: keep provenance and require revalidation rather than copying the old pin as current. Derive preconditions from I2's view; a scheduling edge need not be pinned unless the Task consumes the target's content or output. Keep human Tasks and preflight opt-out subject to existing or explicitly approved authority rules. Do not make a cross-store wait arise solely because a ref is stale. Add migration fixtures for pinned `awaits`, Detail records, converted Tickets and Reviews, multiple pin contexts, and unchanged Tasks.
