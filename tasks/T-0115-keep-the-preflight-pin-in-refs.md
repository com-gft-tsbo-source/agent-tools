---
id: T-01M9D44TS439GX3Y8K9DC4MZWG
handle: T-0115
type: task
title: Keep the Preflight Pin in refs
status: done
revision: 8
created: 2026-12-09T10:03:52.000532200Z
updated: 2026-12-09T12:14:31.227853600Z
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
  - name: no-ordinary-pin
    glob: roadmap/ticket/TICKET-0153-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
preflight-pin:
  revision: 4
  refs:
    TICKET-0151: 3
    TICKET-0149: 3
    TICKET-0150: 3
    TICKET-0120: 3
    TICKET-0129: 4
    TICKET-0134: 3
    TICKET-0137: 3
    TICKET-0153: 3
  matches:
    - TICKET-0151
    - TICKET-0149
    - TICKET-0150
    - TICKET-0120
    - TICKET-0129
    - TICKET-0134
    - TICKET-0137
    - TICKET-0153
---
Deliverable 3 of the phase file (input `phase`): `at-task` keeps its Preflight Pin on the new model, [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `decision`) items 7 to 10 and 12, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down. What makes a Pin stale stays as [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md), [Detailing T-0071: the Preflight Pin](roadmap/ticket/TICKET-0129-detailing-t-0071-the-preflight-pin.md), [A Detail ticket naming a Task as a precondition](roadmap/ticket/TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md) and [A Task's own writes and its Preflight Pin](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) (inputs `waits`, `pin`, `detail-precondition`, `own-writes`) decide; only where it is kept changes (0149 item 2).

- The Preflight's `finish` writes, in one write of the Task under its revision check, the Materialized References (`input` with `via: [id | glob]`, one ref per target however many selections hit it; `detailed-by` for each Detail ticket naming the Task), `pins.preflight` on them and on each `awaits` ref, and `preflight-validation: {revision, policy: v1, run?}`. It replaces the Materialized References of the last Preflight and never touches a manual ref beyond `pins.preflight` on `awaits`; a ref that stays when `awaits` is replaced keeps its Pin.
- `next` and `start` compare on the new model: the union of glob matches is the set of `input` refs with a glob in `via`, compared as today with the legacy `matches`. The own-Run exception, the pending Quality check's exemption, `preflight: none` and the invalidation by a Group update stay as they are.
- `at-task` no longer reads `preflight-pin`: a Task that has only that field has no Validation Record and takes a Preflight again ([The legacy Preflight Pin while P5b is built](roadmap/ticket/TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md), input `legacy`, item 2). Keep the old stale check, unchanged, as a class of its own that the next Task moves into `tools/migrate`. The `lint` error and the refusal of `next` and `start` for the legacy field come with that Task.
- `via` holds the selection kinds, the values `id` and `glob` in that order, never the id or the glob themselves; the Task type's schema says so (an enum `[id, glob]` on `via`), replacing T-0114's description of it.
- The store stamps no ordinary Pin on a ref of a tool-owned rel, not even to a draft ([No ordinary Pin on a Materialized Reference](roadmap/ticket/TICKET-0153-no-ordinary-pin-on-a-materialized-refere.md), input `no-ordinary-pin`): a small change in `common` with a test of its own.
- `show`, `list` and the Stage selection show the new form; `openapi.yaml` describes it, and `tools/CLAUDE.md`'s `at-task` paragraph names `preflight-validation` and the Pins in `refs` instead of `preflight-pin`.

Tests: port `PreflightPinCliTest` and `TicketWaitsCliTest` to the new form, one equivalent assertion for each existing one (the baseline, input `baseline`, lists them by name); add the cases of the phase file's 'Done when' item 3 that are missing (explicit `id` inputs, overlapping globs, new and vanished union matches, new, changed and withdrawn Detail tickets, a missing ref (a pinned ref whose target vanished, `vanished <Handle>`, and a Detail ticket naming the Task without a `detailed-by` ref or a glob match, `new Detail ticket <Handle>`; a ref without `pins.preflight` is not compared, as an unpinned Handle is not today), a missing Validation Record, lifecycle and label changes that make nothing stale), item 4 (own and foreign writes, a Preflight Pin and an ordinary Pin on one target) and item 7 (a concurrent foreign write of the Task at `finish` fails). Plain files and Task matches stay outside the Pin.

## History

- 2026-12-09T10:03:51.939839400Z r1 agent:meta create content — created
- 2026-12-09T11:29:40.691221500Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-09T11:33:36.271721700Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-09T11:33:41.597251100Z agent:coder log lifecycle — Preflight decision [Task]: via holds the selection kinds id and glob, never the id or glob themselves; the Task schema gets an enum on via
- 2026-12-09T11:33:47.152535900Z agent:coder log lifecycle — Preflight decision [decision]: the store stamps no ordinary Pin on a ref of a tool-owned rel (TICKET-0153, amends TICKET-0149), implemented here in common
- 2026-12-09T11:33:52.743124800Z agent:coder log lifecycle — Preflight decision [Task]: a missing ref means a pinned ref whose target vanished and a Detail ticket naming the Task without a detailed-by ref or glob match; unpinned refs stay uncompared
- 2026-12-09T11:34:07.005598400Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled what via holds (the kinds id and glob), no ordinary Pin on tool-owned refs (TICKET-0153) and what a missing ref covers; Task refined and TICKET-0153 added as input.; waiting for approval
- 2026-12-09T11:34:57.091872700Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-09T11:35:16.500215800Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-09T11:47:25.069243900Z agent:coder log lifecycle — PreflightPins on the new model (refs with pins.preflight, input/detailed-by, preflight-validation), LegacyPreflightPins kept, store stamps no ordinary Pin on tool-owned rels and keeps a context Pin whose target vanished; tests ported and added; contract and tools/CLAUDE.md updated; running mvn verify
- 2026-12-09T11:54:03.848610700Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-task keeps its Preflight Pin in refs (pins.preflight on awaits, input with via id/glob and detailed-by refs, preflight-validation) and no longer reads preflight-pin (old check kept in LegacyPreflightPins); tests ported and extended, mvn verify green. Reviewer: two common changes beyond the outputs - TICKET-0153 (no ordinary Pin on tool-owned rels) and a write now keeps a pins.<context> whose target vanished after the ref was written, else a vanished match made the Task unwritable (0149 item 2); finish also removes a legacy preflight-pin; via is restricted to id/glob in document.schema.json and T-0114's fixtures were adapted; show prints refs as stored.; waiting for review
- 2026-12-09T12:14:31.227853600Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0112
