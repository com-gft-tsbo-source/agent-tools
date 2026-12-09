# I7 — Safe orchestration, reliable change propagation and hardening

**Depends on:** I6 and the actual prompt-runner capability (or deliver manual-safe subset first).  
**Outcome:** Integrated scheduling and consistency management, reliable change-to-wave hand-off, recovery and operational limits. Do not turn the Impact store into a second Task List or a universal workflow engine.

## Concepts and objects

| Object | Purpose |
|---|---|
| Run | Existing execution record when the runner is available; distinguish actual agent execution from human action. |
| Scheduler / unified next | Read model over ready Work Items, pending human decisions and Impact assessment work. |
| Execution guard | Explicit, scoped restriction imposed after triage; not automatically inferred from reachability. |
| Change delivery record | Durable occurrence, causal Impact/Item/Task attribution, processing status and idempotency key. |
| Impact closure barrier | Consistent check of all Items, actual remediation and unprocessed causal changes. |
| Recovery | Lease expiry, failed hand-off and idempotent restart/reconciliation. |

```mermaid
flowchart TD
    J["Durable owner change journal"] --> DISP["Idempotent propagation dispatcher"]
    DISP --> I["Impact aggregate"]
    I --> AS["Assessment work / human triage"]
    DEP["Effective dependency view"] --> N["Unified next"]
    AS --> N
    GUARD["Explicit execution guards"] --> N
    N --> R["Agent Run or human action"]
    R --> OWN["Existing owner operations"]
    OWN --> J
    I --> B["Closure barrier"]
    J --> B
```

## Reliable change propagation

I2 captures changes; I5 permits explicit propagation. In this phase connect them reliably. A committed remediation change and its durable journal record must survive a process crash; use an owner-supported atomic commit/outbox equivalent or a recoverable reconciliation mechanism. Do not assume a single atomic transaction across Markdown files. Record causal context before or with the write, then deliver at least once with idempotent processing. Reconcile hand edits folded by owners and supported imports/replacements. Routine lifecycle, History, lease and Impact metadata writes do not trigger content waves unless explicitly classified otherwise.

- A remediation write associated with an open Impact generates a secondary Shockwave in that Impact. If an independent change overlaps several open Impacts, notify their context validity; do not merge unrelated causal processes automatically. Decide ownership of truly shared remediation, record links and make relevant change visible to each without inventing causal history.
- Retry the same occurrence safely; detect delivery failures, unknown causal context and partial snapshot coverage. No silent loss between write and propagation, and no duplicate wave on retry.
- Closure must reconcile actual committed causal changes, outstanding journal delivery, current target versions and graph/policy snapshot under a consistent barrier. Concurrent changes racing close must be serialized or explicitly start a successor/related Impact; never disappear. Closed Impacts remain historical records.

## Readiness and triage

| Condition | Recommended behavior |
|---|---|
| Candidate, pending assessment | Surface warning and route to Preflight/assessment. No global automatic stop. Human may establish an explicit guard. |
| Unaffected, current assessment | No Impact-imposed restriction. |
| Confirmed affected/invalidated | Apply only an authorized scoped guard to relevant work until resolution/verification. |
| Uncertain or stale | Require relevance check where risk or explicit policy warrants; do not infer invalidity. |
| Remediation prerequisite | Must remain schedulable unless blocked by its own genuine prerequisites. |
| Already done Task | Keep history; explicit authorized redo or replacement if needed. |
| Existing open global Blocker | Preserve current two-phase triage semantics unless changed by accepted ADR. |

Any guard that waits on another schedulable item participates in the effective dependency model from I3. Avoid implicit cycles such as a Task waiting for its own remediation/verification, or a guard preventing a research Task needed for the decision that clears it. An exemption is scoped to the authorized remediation, not a blanket bypass of prerequisite checks. If no safe work remains, report exact reasons and required human action rather than spinning. Do not make an Impact Item itself an independent executable Task with duplicate leases/state; schedule an assessment action or existing Task and let the Impact track its result.

## Tools and operational contracts

- `at-prompt-runner`: when implemented, integrate the revised TICKET-0117 scheduling contract with I3's effective prerequisites, human actions and Impact assessment. Return one next action with owner, handle/item ID, execution authority and reason. Keep selection distinct from claim/start. Prioritize prerequisites of relevant blocked work, not every unrelated open Impact; agree exact fairness policy with the human.
- `at-impact`: reconciliation, recovery, claim/release where needed, stale-context validation and guard explanations; closure safety and index rebuilding. No direct writes into other stores.
- `common`: shared graph snapshot/coordination, change-delivery and effective wait validation. Preserve owner autonomy and offline operation.
- `at-task`, `at-roadmap`, `at-doc`: owner-specific recovery and authoritative updates. Extend existing write contracts rather than introducing a bypass.
- Skills / templates: distinguish human hand-offs, runner calls, manual fallback and actual Run IDs. A manual Claude Code session must not invent a Run.

## Validation and operational hardening

Test crash after document write but before delivery, crash after wave append but before acknowledgement, expired claim, stale assessment while another agent corrects a target, concurrent graph changes, and close-vs-write race. Verify indexes can be rebuilt from authoritative files. Record diagnostic coverage, journal backlog, pending/stale counts and resource-limit reasons. Add deterministic fixture tests plus self-hosting dogfooding after human approval; measure runtime and file size with representative large graphs. Preserve backward readability and provide a rollback/migration plan without losing history.

### Deferred optimizations

- Adaptive propagation only after complete traversal is proven and an explicit human-approved pruning contract exists. Never prune all downstream paths solely because one predecessor was unaffected; preserve alternate paths and uncertainty. Compare with complete baseline.
- Incremental graph/index maintenance only with correctness checks against full rebuild.
- Physical partitioning of large Impact files only when contention/size measurements justify it; logical uniqueness and atomic registry merge must remain intact.
- Cross-Impact reuse of semantic judgments only with equivalent target and change context, not merely identical target IDs or content hashes.
- Automatic triggering for arbitrary changes and generalized code-level Fact propagation only after coverage and safety are validated.

## Acceptance criteria

1. A manual and runner-driven workflow yield the same authoritative decisions, remediation and Impact history; no duplicate jobs or false Run records.
2. At-least-once delivery is effectively once per recorded calculation identity, and no committed causal change is silently lost.
3. Scoped guards prevent unsafe execution but permit authorized prerequisite/remediation work; global wait cycles are detected and explained.
4. Unrelated ready Tasks remain schedulable, human action is never impersonated, and stalled work has an actionable reason.
5. Closure races, incomplete graphs, missing owners and resource limits cannot produce a falsely successful Impact.
6. Self-hosting acceptance scenario reaches a verified fixed point; an oscillating correction sequence stops for human triage with history preserved.
7. Optional optimizations remain disabled unless validated against the complete deterministic baseline.

## Validation and execution races

The I0 migration preserves the existing pin behavior; I2 introduces observed-version validation. Harden it here against changes during rendering, Preflight, approval, Execute and verification. Recheck the exact selected versions at commit/finish and before Execute; if work ran against changed prerequisites, record that fact and route to explicit rework or review instead of falsely certifying the result. Define a consistency protocol (bounded validation, lock, snapshot or equivalent) for each cross-owner operation and the remaining unavoidable execution window. Do not promise atomicity across arbitrary files or external hand edits. Reconcile generated refs, selection membership and owner indexes after interrupted writes. Test old and new pin schemas, stale owner indexes, independent reference contexts, concurrent writers, and pin-only metadata not producing a new Impact. Adopt expected-own-write acknowledgement only for an explicitly validated intended change; foreign or unverified content must not advance a pin. Resolve the scope of run attribution across `at-doc` and `at-roadmap` (including TICKET-0141 or successors). Keep the current compatibility behavior until the new policy is accepted and tested.
