# I2 — Shared Relationship Graph and change capture

**Depends on:** I1.  
**Outcome:** A deterministic, read-only cross-owner relationship model usable by existing and future tools, plus a reliable before/after change representation. Existing scheduling behavior remains unchanged in this phase.

## Concepts and objects

| Object | Purpose and ownership |
|---|---|
| Document Node | Stable Document ID, informational Handle, type, owner, content revision, state and optional hash; authoritative data stays with the owner. |
| Artifact Node | Optional supported non-Document target, e.g. normalized Workspace path, template or glob; namespace distinct from Document IDs. |
| Relationship Edge | Stable source/target identities, relation kind, origin field, direction as stored, provenance, optional pin and qualifiers. Parallel edges are legal. |
| Graph Snapshot | Consistent versioned read view of nodes and edges, including coverage and unresolved references. |
| Change | Unique occurrence ID, origin(s), before/after revision/content hash, changed fields/edges, optional replacement ID and causal metadata. Not a new Document Type initially. |
| Change Journal | Durable owner-backed change records or equivalent recoverable mechanism; implementation choice to settle. |
| Validation Context | Shared version observations, policy and change comparison; reusable by Preflight, assessment and verification, not a new Document Type. |
| Precondition View | Direct validated prerequisites, selection membership and applicable pin context; not a scheduling graph. |
| Graph Projection | A view selecting/transforming normalized edges for an explicit purpose; never modifies authoritative data. |

```mermaid
flowchart TD
    R["at-roadmap"] --> X["Owner enumeration and resolution contracts"]
    T["at-task"] --> X
    D["at-doc"] --> X
    U["Other registered owners"] --> X
    X --> N["Normalized nodes and edges"]
    N --> G["Graph Snapshot"]
    G --> PRE["Precondition view"]
    PRE --> VAL["Shared version comparison"]
    G --> DEP["Dependency projection - I3"]
    G --> IMP["Impact projection - I4"]
    R --> J["Change capture"]
    T --> J
    D --> J
    J --> C["Before/after change record"]
```

## Relationship inventory

| Source field or mechanism | Normalized relation (stored source to target) |
|---|---|
| `refs[]` | `depends-on`, `derives-from`, `implements`, `reviews`, `supersedes`, `awaits`, `part-of`, `amends`, `details`, registered extensions; keep I0 pin context, selection provenance and comparison mode. Do not duplicate normalized edges from inputs and generated refs. |
| Task/Set/Loop `group` | Membership to Group; separate from inherited defaults or effective variable values. |
| Detail Ticket `tasks` | Detail record to affected Tasks; descriptive, not a prerequisite by itself. |
| Task `inputs[].id`, `.glob`, `.from` | Consumer to Document, resolved file match or Loop; distinguish declared pattern from match and known producer. |
| Task `outputs[]` | Producer to named file, enrich target or output declaration; link realized Documents through their actual provenance, not fabricated IDs. |
| Set `generator.task`, `.outputs-of`; Task `update` | Generator dependencies and Set update relations. |
| Loop `for-each.set`, `do`, instance provenance | Iteration and expansion relationships; inline declarations versus materialized instances. |
| `evidence[]`, Research Note `sources[]` | Evidence/source links, hash where available; external URLs do not require fetching for graph creation. |
| `template`, variable/default inheritance | Effective resolved template and actual applicable variable sources where deterministically available. |
| `run`, review approval, Run target | Execution and provenance relationships; mark unavailable/stub data rather than fabricating. |
| Map closure, Loop completion, Blocker naming Ticket | Derived or effective readiness relationships; keep derivation provenance separate from explicit refs. |

Markdown text references are not reliable typed edges unless an agreed extractor and semantics exist. Arbitrary business relationships remain outside coverage; report that limitation. Unknown type extensions must be preserved, not silently discarded.

## Technical design and tools

- Reuse the `common` type registry, owner references and graph machinery. Extend owner contracts for authoritative enumeration and edge extraction where existing `resolve` cannot provide reverse traversal. No direct import of another owner's Java implementation.
- Keep one normalized edge orientation (declaring source -> target). Dependency and impact traversals interpret that orientation independently. Do not equate any semantic edge with a scheduling prerequisite automatically.
- Generalize I0 pin resolution into a shared Precondition View and version comparator. Use explicit content/operational/selection semantics rather than a blanket global graph revision. Preserve ordinary Reference Pin and Review pin contracts. Represent changes by occurrence, before/after versions, fields and causal run/task/impact metadata; provenance is not proof of validity.
- Add an optional diagnostic graph command or read-model endpoint; preserve existing `at-task graph`, `at-doc graph`, `at-roadmap graph` behavior. Exact executable naming is open; no separate store is required.
- Capture changes at accepted content writes, including owner revision/folded hand edits, imports, deletion, replacement and reference changes. Record the before-image of affected graph edges before destructive changes; maintain sufficient content evidence/diff for assessment. Git history may assist diagnostics but must not be required by the product.
- A graph snapshot must identify both node and edge coverage and its version or canonical fingerprint; handle dirty indexes and concurrent owner writes using a validated snapshot/retry or equivalent consistent protocol. A hash alone is not a historical snapshot.
- Distinguish `revision`, `content-revision`, canonical content hash and unique change occurrence. Preserve content-changing transitions even if a type lacks a dedicated content revision. Routine history, claims, leases and lifecycle changes are not content changes unless their semantics alter a relevant prerequisite or relationship.
- Retain tombstone identity and before/after edges for deletes and supersession. Do not assume a successor has the same Document ID; include old/new identities explicitly. Capture old glob matches where supported.

## Acceptance criteria

1. Forward and reverse queries resolve across owners in a fixture with Map, Ticket, Task, Spec, ADR and Review Report.
2. Graph preserves parallel edge types and extension metadata; repeated runs over identical input yield identical normalized order and fingerprints.
3. Missing target, stale index, unavailable owner and unsupported relation sources yield explicit diagnostics; results cannot be falsely labelled complete.
4. Membership, generated data, provenance, pins and effective prerequisite derivations remain distinguishable.
5. A changed/removed relationship, deleted target, renamed path and superseded ADR remain traceable using captured before and after state without git.
6. Concurrent writes cannot produce an unnoticed mixed snapshot; retry/fail explicitly when consistency cannot be proven.
7. Existing owner write APIs, lifecycle and readiness tests remain unchanged and passing.

## Precondition validation and concurrency contract

I0 must not depend on this graph. Here extract its deterministic selection resolver, revision comparator and validation observations into reusable contracts in `common`. Capture actual observed versions during rendering/reading, revalidate before Preflight finish and before Execute, and fail/retry when observations cannot be established. Do not simply pin the latest revision at finish. Explicitly distinguish content version from lifecycle/availability and from execution-time dependency completion. Preserve existing behavior until the stronger contract is enabled and tested. Decide supported file/template fingerprints and effective configuration scope; do not silently include all Workspace files. A metadata-only pin renewal must not create a semantic propagation loop. Test a foreign update between read and finish, new/vanished selection matches, independent parallel references with different validation contexts, and a mixed own/foreign run change. I7 completes execution-window and recovery hardening.
