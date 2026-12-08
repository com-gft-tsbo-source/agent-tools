# I5 — Persistent Impact aggregate and secondary propagation

**Depends on:** I4.  
**Outcome:** Durable management of the entire causal correction process, with one shared registry of affected objects and immutable primary/secondary Shockwaves. The workflow can be driven manually before any automated orchestration.

## Architecture decision

Replace the earlier proposal of independent Chained Impacts with **one Impact Document per causally connected correction process**. There is one Primary Shockwave (which may have multiple Origins) and zero or more Secondary Shockwaves. Each new content change caused by remediation is recorded in the same Impact. Independent changes normally start separate Impacts; overlap alone does not establish causality.

## Concepts and objects

| Object | Ownership and identity |
|---|---|
| Impact (`IMPACT-xxxx`) | New Document Type owned by `at-impact`, e.g. `impacts/IMPACT-xxxx-slug.md`. Logical Aggregate Root. |
| Shockwave (`SW1`, `SW2`, ...) | Immutable nested record; local ID, generation, change occurrence(s), origin(s), graph/policy version, candidate reachability and parent causal links. |
| Reachability | Immutable association of Shockwave to Impact Item, distance and predecessor/path information. |
| Impact Item (`I1`, `I2`, ...) | Nested Entity; exactly one per target Document ID per Impact, regardless of how many waves reach it. |
| Assessment | Append-only semantic judgment, target version, exact considered change/context set, author and evidence. |
| Remediation | Authorized intended correction, linked existing Task/Ticket or authorized direct owner action; actual resulting changes. |
| Verification | Evidence of successful handling under current context, reviewer/author and evaluated version. |
| Change | I2 occurrence ID; deduplicates retry, not all future transitions with equal content. |

```mermaid
classDiagram
    class Impact
    class Shockwave
    class Reachability
    class ImpactItem
    class Assessment
    class Remediation
    class Verification
    class Document
    class Change
    Impact "1" *-- "1..*" Shockwave
    Impact "1" *-- "0..*" ImpactItem
    Shockwave "1" *-- "0..*" Reachability
    Reachability --> ImpactItem
    Shockwave --> Change : origins
    Shockwave --> Shockwave : caused-by
    ImpactItem --> Document : target
    ImpactItem "1" *-- "0..*" Assessment
    ImpactItem "1" *-- "0..*" Remediation
    ImpactItem "1" *-- "0..*" Verification
    Remediation --> Document : task or ticket
    Remediation --> Change : result
```

The graph permits multiple parents for a secondary wave when a correction handles multiple earlier changes. Primary generation is 0; secondary generation is 1 + maximum parent generation (longest causal depth). Distance is shortest traversal length *within a particular Shockwave*, not generation. A target appearing in multiple waves gets multiple reachability entries, not multiple Items.

## Proposed storage

Use existing Document identity, YAML frontmatter, Markdown narrative/history, revisions and owner conventions. The following is abbreviated; all mandatory common fields and Document IDs must be present in production. Internal local IDs are not globally addressable Document Handles.

```yaml
type: impact
handle: IMPACT-0001
status: open
revision: 12
trigger:
  discovered-in: T-0042
  description: Contradiction with architecture decision
shockwaves:
  - id: SW1
    generation: 0
    change-id: C-0001
    origins:
      - document: ADR-0007
        before-revision: 3
        after-revision: 4
    graph-hash: example-g1
    policy: default-v1
    complete: true
    candidates:
      - item: I1
        distance: 1
        relations: [depends-on]
      - item: I2
        distance: 2
        relations: [depends-on, implements]
  - id: SW2
    generation: 1
    caused-by: [SW1]
    remediation-of: [I1]
    change-id: C-0002
    origins:
      - document: SPEC-0003
        before-revision: 5
        after-revision: 6
    graph-hash: example-g2
    policy: default-v1
    complete: true
    candidates:
      - item: I2
        distance: 1
        relations: [implements]
      - item: I3
        distance: 2
        relations: [implements, reviews]
items:
  - id: I1
    target: SPEC-0003
    status: resolved
    assessments:
      - id: A1
        target-revision: 5
        considered-changes: [C-0001]
        considered-shockwaves: [SW1]
        verdict: affected
        reasoning: Incompatible persistence contract
    remediation:
      - action: revise
        ref: SPEC-0003
        result-change: C-0002
    verifications:
      - result: passed
        target-revision: 6
        considered-changes: [C-0001, C-0002]
  - id: I2
    target: T-0042
    status: pending
  - id: I3
    target: REVIEW-0012
    status: pending
```

In production retain all I4 reachability/provenance information, evaluated target content version/hash, context fingerprint, author/time and authorization. Keep canonical registry indexed by target ID; an Impact Item for an old superseded Document is not silently merged into a different successor ID. Link predecessor/successor for coordinated remediation. Artifact nodes may mediate traversal; initially only Document candidates become Items unless I1 explicitly approves artifact Items with their own stable identity rules.

## Merge, deduplication and assessment validity

- `propagate` appends an immutable wave and upserts registry Items by stable target ID in one revision-controlled operation. Same change occurrence + graph snapshot + policy calculation is idempotent. An explicit recalculation on a different snapshot produces a new linked calculation record (revision of a calculation, not fictitious causal generation); settle its labeling/semantics. Never mutate old candidates or remove historical Items just because a new graph cannot reach them.
- Existing pending Item gets more reachability/context, not a duplicate task. A currently claimed assessment is not allowed to publish against an outdated context. Assessments and verifications carry the exact target version and considered change/graph context.
- Reuse an existing judgment only if the relevant context and target version are demonstrably covered. An unfamiliar change conservatively marks an assessment stale or schedules a bounded relevance check. No assumption that same Document hash means same surrounding context. New secondary changes may require revisiting a previously resolved Item; deduplication does not guarantee one assessment per target forever.
- Retain previous assessments and remediation attempts. One remediation Task may address several Items; multiple Tasks/Tickets may be required for one Item. Track actual results, not duplicate execution state; query owner state and report unresolved references.
- Newly committed remediation changes must be recorded before closure; I5 uses explicit operator propagation and reconciliation against the I2 journal. I7 adds reliable automation.

## Lifecycle

Store aggregate lifecycle `draft`, `open`, `resolved`, `closed`, `cancelled` (names proposed). `resolved` means all current Items handled and known changes propagated, awaiting explicit close. A new relevant change before close returns it to `open`. `closed` and `cancelled` are terminal historical states; genuinely later changes create a related Impact, not a silent edit. Cancellation requires human reason and is not successful completion.

Store Item workflow status independently from verdict. A minimal model may use `pending`, `assessing`, `assessed`, `awaiting-approval`, `planned`, `remediating`, `verifying`, `resolved`, `stale`. Derived blocked/progress reasons need not be stored. Verdicts are `unaffected`, `affected`, `invalidated`, `obsolete`, `uncertain`. `uncertain` requires further inquiry, not immediate infinite retry. A resolved unaffected Item needs a current justified assessment; affected Items need authorized remediation and current verification. An explicitly accepted no-action risk needs a recorded human waiver and rationale, not a fake successful verification.

```mermaid
stateDiagram-v2
    [*] --> pending
    pending --> assessing
    assessing --> resolved: justified unaffected
    assessing --> assessed: affected or invalidated or obsolete
    assessing --> pending: uncertain and new evidence needed
    assessed --> awaiting_approval
    awaiting_approval --> planned: authorized
    awaiting_approval --> assessed: rejected
    planned --> remediating
    remediating --> verifying
    verifying --> resolved: verified
    verifying --> planned: unsuccessful
    resolved --> stale: new relevant context
    stale --> pending: reassess
```

## Tools and concurrency

- `at-impact` owns `create`, `show`, `list`, `find --target`, `propagate`, `next`, `assess`, `link`, `verify`, `progress`, `graph`, `close`, `cancel`, `lint`, `resolve`, `reindex`; extend the I4 contract. `next` selects pending/stale actionable Items in deterministic distance order (minimum distance among unconsidered waves), respecting explicit remediation prerequisites. No selection alone claims or changes a target.
- Use one file per Impact in v1, OCC on aggregate revision, atomic file replacement and existing owner/index conventions. Optional item claims with lease/revision tokens enable concurrent assessment; never overwrite another item's updates. Re-read and merge disjoint changes after conflict; same Item stale context requires reassessment. Keep logical identity independent of physical layout; split into files later only after measured contention.
- Exclude Impact tracking writes from propagation. Use owner operations for corrections; `at-impact` never rewrites another owner's document directly.
- Detect repeated propagation retries via occurrence ID. Detect possible oscillation via repeated relevant content/graph state fingerprints, and use configurable iteration/resource limits with explicit human triage. Do not deduplicate genuine A->B->A transitions by hash alone.

## Closure and acceptance criteria

1. Primary and secondary waves reaching the same Task yield one Item and two immutable reachability records; no duplicate assessment if context is covered.
2. New unconsidered change marks a previously resolved Item stale; old assessments remain auditable. A new target joins the registry; removed reachability never erases history.
3. Concurrent writes and stale claims are rejected/retried without losing history; repeated propagation request is idempotent.
4. Linked remediation completion alone does not resolve an Item; verification and necessary approval are required.
5. `close` refuses pending/stale/uncertain Items, unfinished or failed required remediation, unprocessed causal changes and incomplete calculations unless an explicit approved scope/risk exception is recorded. Revalidate under a consistent snapshot at closure.
6. A cyclic graph terminates; repeated semantic correction oscillation causes an explicit stop, not infinite automatic propagation.
7. Reverse target lookup, progress, explainable wavefronts and causal visualization work. Closed history remains readable without rerunning the current graph.

## Shared validation context and reference renewal

Use the I2 version/change comparison contract for Assessments and Verification, including exact target version, considered change occurrences and the versions of relevant supporting references. The Impact retains immutable evidence of what was assessed; it must not rely on the current mutable `refs` array as its historical record. `at-impact` may recommend a scoped pin renewal, but only the authoritative owner may write it after explicit validation of that relationship and version. An unaffected verdict or completed remediation is insufficient to refresh every pin. If reference context changes before submission, reject or mark the assessment stale; preserve previous evidence. Record the verified target version and any still-unconsidered changes. Verify that administrative pin changes do not create secondary Shockwaves, while actual semantic changes do.
