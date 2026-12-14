---
id: T-01M9TAM1FXDZ9QB0WPPNYVN2X5
handle: T-0123
type: task
title: A Loop and its Group's defaults
status: draft
revision: 1
created: 2026-12-14T13:07:09.455017100Z
updated: 2026-12-14T13:07:09.455017100Z
author: agent:meta
refs:
  - id: T-01M9TAKVNTF0GF9TGNGS2WB9RF
    rel: depends-on
    handle: T-0122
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
---
Deliverable 3 of the phase file (input `phase`): a Loop takes its Group's defaults, as [A Loop and its Group's defaults](roadmap/ticket/TICKET-0147-a-loop-and-its-group-s-defaults.md) (input `decision`) decides, with the merge of [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) (input `stages`) item 2 and Loop expansion of [Sets and iteration](roadmap/ticket/TICKET-0012-sets-and-iteration.md) (input `sets`).

- Planning applies the Group's defaults to type `loop`, including `defaults.preflight`, `defaults.quality-check` and `defaults.consult`; the Loop stores its own block's fields over a copy of the Group's default over the built-in block, a `when` list replacing the Group's.
- Loop expansion copies the merged block to the Instance Tasks; a Loop step still takes none of its own. Loops created before keep the blocks they store.
- `at-task create`'s help says so. Test with a Group whose `preflight.always` is true and which has a quality-check default: the Loop's Instance Tasks get both.

## History

- 2026-12-14T13:07:09.407357200Z r1 agent:meta create content — created
