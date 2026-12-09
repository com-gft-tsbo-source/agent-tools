---
id: T-01M9D44TS439GX3Y8K9DC4MZWG
handle: T-0115
type: task
title: Keep the Preflight Pin in refs
status: draft
revision: 1
created: 2026-12-09T10:03:52.000532200Z
updated: 2026-12-09T10:03:52.000532200Z
author: agent:meta
refs:
  - id: T-01M9D44D0NHDB2AG5K5R0VD3HG
    rel: depends-on
    handle: T-0114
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
  - name: waits
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: pin
    glob: roadmap/ticket/TICKET-0129-*.md
  - name: detail-precondition
    glob: roadmap/ticket/TICKET-0134-*.md
  - name: own-writes
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: baseline
    glob: architecture/roadmap/reviews/phase-5b-baseline.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 3 of the phase file (input `phase`): `at-task` keeps its Preflight Pin on the new model, [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `decision`) items 7 to 10 and 12, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down. What makes a Pin stale stays as [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md), [Detailing T-0071: the Preflight Pin](roadmap/ticket/TICKET-0129-detailing-t-0071-the-preflight-pin.md), [A Detail ticket naming a Task as a precondition](roadmap/ticket/TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md) and [A Task's own writes and its Preflight Pin](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (inputs `waits`, `pin`, `detail-precondition`, `own-writes`) decide; only where it is kept changes (0149 item 2).

- The Preflight's `finish` writes, in one write of the Task under its revision check, the Materialized References (`input` with `via: [id | glob]`, one ref per target however many selections hit it; `detailed-by` for each Detail ticket naming the Task), `pins.preflight` on them and on each `awaits` ref, and `preflight-validation: {revision, policy: v1, run?}`. It replaces the Materialized References of the last Preflight and never touches a manual ref beyond `pins.preflight` on `awaits`; a ref that stays when `awaits` is replaced keeps its Pin.
- `next` and `start` compare on the new model: the union of glob matches is the set of `input` refs with a glob in `via`, compared as today with the legacy `matches`. The own-Run exception, the pending Quality check's exemption, `preflight: none` and the invalidation by a Group update stay as they are.
- `at-task` no longer reads `preflight-pin`: a Task that has only that field has no Validation Record and takes a Preflight again ([The legacy Preflight Pin while P5b is built](roadmap/ticket/TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md), input `legacy`, item 2). Keep the old stale check, unchanged, as a class of its own that the next Task moves into `tools/migrate`. The `lint` error and the refusal of `next` and `start` for the legacy field come with that Task.
- `show`, `list` and the Stage selection show the new form; `openapi.yaml` describes it, and `tools/CLAUDE.md`'s `at-task` paragraph names `preflight-validation` and the Pins in `refs` instead of `preflight-pin`.

Tests: port `PreflightPinCliTest` and `TicketWaitsCliTest` to the new form, one equivalent assertion for each existing one (the baseline, input `baseline`, lists them by name); add the cases of the phase file's 'Done when' item 3 that are missing (explicit `id` inputs, overlapping globs, new and vanished union matches, new, changed and withdrawn Detail tickets, a missing ref, a missing Validation Record, lifecycle and label changes that make nothing stale), item 4 (own and foreign writes, a Preflight Pin and an ordinary Pin on one target) and item 7 (a concurrent foreign write of the Task at `finish` fails). Plain files and Task matches stay outside the Pin.

## History

- 2026-12-09T10:03:51.939839400Z r1 agent:meta create content — created
