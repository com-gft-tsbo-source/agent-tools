---
id: T-01M9TAM1FXDZ9QB0WPPNYVN2X5
handle: T-0123
type: task
title: A Loop and its Group's defaults
status: done
revision: 8
created: 2026-12-14T13:07:09.455017100Z
updated: 2026-12-14T15:12:45.959587400Z
author: agent:meta
refs:
  - id: T-01M9TAKVNTF0GF9TGNGS2WB9RF
    rel: depends-on
    handle: T-0122
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9CX01CJY17FYG0VX54VHBFC
    rel: input
    handle: TICKET-0147
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: input
    handle: TICKET-0033
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: input
    handle: TICKET-0012
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0147-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: sets
    glob: roadmap/ticket/TICKET-0012-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 3 of the phase file (input `phase`): a Loop takes its Group's defaults, as [A Loop and its Group's defaults](roadmap/ticket/TICKET-0147-a-loop-and-its-group-s-defaults.md) (input `decision`) decides, with the merge of [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) (input `stages`) item 2 and Loop expansion of [Sets and iteration](roadmap/ticket/TICKET-0012-sets-and-iteration.md) (input `sets`).

- Planning applies the Group's defaults to type `loop` as it does to a Task: every field a Loop allows and leaves out comes from the Group's defaults (`vars`, `render` and `delims` too), and `defaults.preflight`, `defaults.quality-check` and `defaults.consult` are merged: the Loop stores its own block's fields over a copy of the Group's default over the built-in block, a `when` list replacing the Group's.
- Loop expansion copies the merged block to the Instance Tasks; a Loop step still takes none of its own. Loops created before keep the blocks they store.
- Out of scope: the Group's other defaults (`role`, `template`, `review`, `inputs`, …) still do not reach Instance Tasks, which take only their step's fields; an open decision ticket asks about that, and this Task does not wait on it.
- `at-task create`'s help says so. Test with a Group whose `preflight.always` is true and which has a quality-check default: the Loop's Instance Tasks get both. Test also that a Group's `defaults.render` reaches a Loop created in it, and that a Loop's own block field wins over the Group's.

## History

- 2026-12-14T13:07:09.407357200Z r1 agent:meta create content — created
- 2026-12-14T14:09:11.108299100Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-14T14:11:20.828729800Z r3 agent:coder refine content {description} — refined
- 2026-12-14T14:11:30.375366400Z agent:coder log lifecycle — Preflight decision: a Loop takes every Group default a Loop allows, as a Task does (vars, render, delims too), the three blocks merged field by field
- 2026-12-14T14:11:33.917664700Z agent:coder log lifecycle — Preflight decision: the Group's other defaults reaching Instance Tasks stays out of T-0123; opened TICKET-0159, undecided, not awaited
- 2026-12-14T14:11:40.565714500Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight found two open points: a Loop takes every Group default it allows (description refined), and Instance Tasks taking the Group's other defaults went to the open ticket TICKET-0159, not awaited; waiting for approval
- 2026-12-14T14:12:15.177972800Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-14T14:12:28.779267300Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-14T14:23:21.855151400Z agent:coder log lifecycle — Planning applies the Group's defaults to a Loop (all but a Set), the Preflight block merged for a Loop too; create's help says so; LoopDefaultsCliTest; mvn verify green; md output of create checked
- 2026-12-14T14:23:26.760053600Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: A Loop takes its Group's defaults as a Task does and its Instance Tasks inherit the merged blocks (Planning.create, openapi.yaml create help, LoopDefaultsCliTest); beyond the outputs look at Planning.preflightOnCreate, where a Loop's Preflight block is now merged with the Group's too, and at TICKET-0159 (Instance Tasks and the Group's other defaults), left open; waiting for review
- 2026-12-14T15:12:45.959587400Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0121
