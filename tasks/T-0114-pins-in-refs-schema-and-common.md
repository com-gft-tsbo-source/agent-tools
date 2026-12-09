---
id: T-01M9D44D0NHDB2AG5K5R0VD3HG
handle: T-0114
type: task
title: 'Pins in refs: schema and common'
status: draft
revision: 1
created: 2026-12-09T10:03:37.901392300Z
updated: 2026-12-09T10:03:37.901392300Z
author: agent:meta
refs:
  - id: T-01M9D445NW3J2D3RA7ZD0QBZK3
    rel: depends-on
    handle: T-0113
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
---
Deliverable 2 of the phase file (input `phase`): the schema and `common` side of [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `decision`) items 6 to 9 and 11, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down. It builds on [Pinning what a ref was read at](roadmap/ticket/TICKET-0083-pinning-what-a-ref-was-read-at.md) (input `pinning`, item 1 amended by 0149) and [Detailing pins in common](roadmap/ticket/TICKET-0085-detailing-pins-in-common.md) (input `pins-common`); the baseline (input `baseline`) names the code as it is.

- `types/document.schema.json`: a ref may carry `pins`, a map keyed by Pin Context, P5b knowing only `preflight`, each `{revision: <integer>}`; and `via`, a list of input ids and globs. The ordinary Pin stays `refs[].revision`.
- `types/task.schema.json`: the tool-owned rels `input` (targets: every type of `at-doc` and `at-roadmap` except `task`) and `detailed-by` (targets: `ticket`) beside `awaits`; the Tool field `preflight-validation: {revision, policy, run?}`. `preflight-pin` stays, described as legacy, as [The legacy Preflight Pin while P5b is built](roadmap/ticket/TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md) (input `legacy`) item 1 decides.
- `common` (`Pins`, `DocumentStore`): validates `pins.<context>` syntactically only (a known context, an integer from 1 to the target's revision), never stamps or renews such a Pin; the rule for targets without a content revision and the stale-Pin reporting stay on `revision`. A Task has at most one ref per `(rel, id)`, the id canonical, checked by `validate` and `lint`; other Document types get no new rule.
- `at-doc` (and `update`, `refine` of `at-task`, which take no such refs today) refuse the rels `input` and `detailed-by`; a manual ref never carries them.
- Every Tool keeps `pins` and `via` on its writes: a test per writing Tool (`at-doc`, `at-roadmap`, `at-review`, `at-task`) on a file whose refs carry them.

Nothing writes or reads a Preflight Pin in `refs` yet; that is the next Task. Tests: the schema fixtures, the syntactic checks and their exit codes, `(rel, id)` uniqueness in `validate` and `lint`, the refusals, the preservation tests. Update the contracts and `CONTEXT.md` where a term changes.

## History

- 2026-12-09T10:03:37.847697400Z r1 agent:meta create content — created
