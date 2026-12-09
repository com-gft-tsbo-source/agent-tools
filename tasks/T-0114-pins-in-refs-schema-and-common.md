---
id: T-01M9D44D0NHDB2AG5K5R0VD3HG
handle: T-0114
type: task
title: 'Pins in refs: schema and common'
status: done
revision: 9
created: 2026-12-09T10:03:37.901392300Z
updated: 2026-12-09T13:30:20.892307300Z
author: agent:meta
refs:
  - id: T-01M9D445NW3J2D3RA7ZD0QBZK3
    rel: depends-on
    handle: T-0113
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: input
    handle: TICKET-0151
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: input
    handle: TICKET-0149
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D419A2X2DXR1RZ3E3ECY9J
    rel: input
    handle: TICKET-0150
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: input
    handle: TICKET-0083
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYGVGQT4F46VZQ31W3N
    rel: input
    handle: TICKET-0085
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: detailed-by
    handle: TICKET-0151
    pins:
      preflight:
        revision: 3
group: p5b
role: coder
template: work-on-task
review: human
labels: []
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: legacy
    glob: roadmap/ticket/TICKET-0150-*.md
  - name: pinning
    glob: roadmap/ticket/TICKET-0083-*.md
  - name: pins-common
    glob: roadmap/ticket/TICKET-0085-*.md
  - name: baseline
    glob: architecture/roadmap/reviews/phase-5b-baseline.md
outputs:
  - path: types/document.schema.json
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 2 of the phase file (input `phase`): the schema and `common` side of [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `decision`) items 6 to 9 and 11, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down. It builds on [Pinning what a ref was read at](roadmap/ticket/TICKET-0083-pinning-what-a-ref-was-read-at.md) (input `pinning`, item 1 amended by 0149) and [Detailing pins in common](roadmap/ticket/TICKET-0085-detailing-pins-in-common.md) (input `pins-common`); the baseline (input `baseline`) names the code as it is.

- `types/document.schema.json`: a ref may carry `pins`, a map keyed by Pin Context, P5b knowing only `preflight`, each `{revision: <integer>}`; and `via`, a list of input ids and globs. The ordinary Pin stays `refs[].revision`.
- `types/task.schema.json`: the tool-owned rels `input` (targets: every type of `at-doc` and `at-roadmap` except `task`) and `detailed-by` (targets: `ticket`) beside `awaits`; the Tool field `preflight-validation: {revision, policy, run?}`. `preflight-pin` stays, described as legacy, as [The legacy Preflight Pin while P5b is built](roadmap/ticket/TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md) (input `legacy`) item 1 decides.
- `common` (`Pins`, `DocumentStore`): validates `pins.<context>` syntactically only (a known context, an integer from 1 to the target's revision), never stamps or renews such a Pin; the rule for targets without a content revision and the stale-Pin reporting stay on `revision`. A Task has at most one ref per `(rel, id)`, the id canonical, checked by `validate` and `lint`; other Document types get no new rule.
- `at-doc` (and `update`, `refine` of `at-task`, which take no such refs today) refuse the rels `input` and `detailed-by`; a manual ref never carries them.
- Every Tool keeps `pins` and `via` on its writes: a test per writing Tool (`at-doc`, `at-roadmap`, `at-review`, `at-task`) on a file whose refs carry them.

Settled with the human in the Preflight (2026-12-09):

1. **Targets by owner**: an `x-rels` entry may name `owners` (Tools, matched against the target type's `x-owner`) beside `targets`; `RelDefinition` and `TypeRegistry` read it, `checkRel` checks it. `input` declares `owners: [at-doc, at-roadmap]`, which leaves `task` out by itself; `detailed-by` keeps `targets: [ticket]`.
2. **Tool-owned rels**: an `x-rels` entry may say `tool-owned: true`; `input` and `detailed-by` do. A hand edit of a Task that adds, removes or changes a tool-owned ref is refused by the next write that folds it (exit 5, naming the ref), like a hand edit of a Tool field, and `at-task lint` reports it as an error. `at-doc` refuses the rels already, since only `task` declares them: a test shows it. `update` and `refine` take no refs: a test shows a body `refs` stays refused.
3. **One ref per `(rel, id)`**: a type key `x-unique-refs: true`, set only in `task.schema.json`, checked in `TypeRegistry`, so `at-doc validate`, every write and `at-task lint` report it. `validate` compares the ids as written; writes and `lint` resolve each id to its canonical ID first, so a Handle and the ID of one target are a duplicate. A write is refused (exit 5), `lint` reports an error.
4. **`pins` and `via`**: in the schema `pins` has `propertyNames` `[preflight]`, each value `{revision: integer}`, required and closed (`additionalProperties: false`); `via` is an array of strings, valid only on an `input` ref (a schema-level violation elsewhere); the ref item stays open. `common` checks a `pins.<context>.revision` from 1 to the target's current revision and that the target exists: exit 5 on a write naming the ref, an error in `lint`. The rule that only a `reviews` ref pins a target without a content revision does not apply to `pins`; `common` never stamps a `pins` value and never reports one in `stale-pins`.

Nothing writes or reads a Preflight Pin in `refs` yet; that is the next Task. Tests: the schema fixtures (`owners`, `tool-owned`, `x-unique-refs`, `pins`, `via`), the syntactic checks and their exit codes, `(rel, id)` uniqueness in `validate`, writes and `lint`, the hand-edit refusal of a tool-owned ref, the refusals of `at-doc`, `update` and `refine`, the preservation tests. Update the contracts and `CONTEXT.md` where a term changes.

## History

- 2026-12-09T10:03:37.847697400Z r1 agent:meta create content — created
- 2026-12-09T10:39:30.101760600Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-09T10:42:17.940459000Z r3 agent:coder refine content {description} — refined
- 2026-12-09T10:42:27.310103400Z agent:coder log lifecycle — Preflight decision: Q1 targets by owner: an x-rels owners key, input owners [at-doc, at-roadmap]
- 2026-12-09T10:42:32.739591000Z agent:coder log lifecycle — Preflight decision: Q2 tool-owned: true in x-rels; a hand edit of such a ref refused like a Tool field (exit 5), lint error
- 2026-12-09T10:42:37.593918300Z agent:coder log lifecycle — Preflight decision: Q3 x-unique-refs: true on task, checked in TypeRegistry; validate as written, writes and lint canonical; exit 5 / lint error
- 2026-12-09T10:42:44.440447100Z agent:coder log lifecycle — Preflight decision: Q4 pins closed with context preflight, via only on input refs; range check exit 5 on writes, lint error; no stamping, no stale-pins
- 2026-12-09T10:42:57.231010800Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled four open points with the human (rel owners, tool-owned rels, x-unique-refs, pins/via checks) and refined the description; waiting for approval
- 2026-12-09T10:44:49.429828400Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-09T10:45:03.080070200Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-09T11:04:24.888190400Z agent:coder log lifecycle — Schemas: pins/via on refs, rels input and detailed-by (owners, tool-owned, via), x-unique-refs, preflight-validation; preflight-pin marked legacy
- 2026-12-09T11:04:29.031705800Z agent:coder log lifecycle — common: RelDefinition owners/toolOwned/via, TypeRegistry checks, DocumentStore pins range check, Written.toolRefs and the hand-edit refusal, canonical duplicates in lint; at-task Tool field preflight-validation
- 2026-12-09T11:04:33.745975900Z agent:coder log lifecycle — Tests and docs: TypeRegistryTest, DocumentStoreTest, PinsCliTest, ReviewCliTest, TicketCliTest, PinsInRefsCliTest; contracts of at-doc, at-roadmap, at-task and tools/CLAUDE.md; mvn verify green, 1727 tests; lint of the repo unchanged
- 2026-12-09T11:04:39.995918600Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Pins in refs in schema and common: pins and via on refs, the tool-owned Task rels input and detailed-by, x-unique-refs and preflight-validation, checked and kept by every Tool's writes; waiting for review
- 2026-12-09T11:07:43.951681600Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0111
- 2026-12-09T13:30:20.892307300Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
