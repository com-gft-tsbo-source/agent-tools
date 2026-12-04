---
id: T-01M906PHD8PNWSZ7PP9SZK1A1N
handle: T-0087
type: task
title: Supersede the Transformation Plan for the new phase list
status: draft
revision: 1
created: 2026-12-04T09:38:21.754489500Z
updated: 2026-12-04T09:38:21.754489500Z
author: agent:meta
refs: []
group: p4
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0138-*.md
  - name: plan
    id: PLAN-0001
  - name: phases
    glob: architecture/roadmap/phase-*.md
  - name: plan-rules
    glob: roadmap/ticket/TICKET-0069-*.md
outputs:
  - type: transformation-plan
rework: 0
attempts: 0
blockers: []
---
The Group list of the Transformation Plan (input `plan`) changed with [Tools first: renumbering the phases after P3](roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md) (input `decision`), so it is superseded, as its section Rolling wave and [The framework's Transformation Plan](roadmap/ticket/TICKET-0069-the-framework-s-transformation-plan.md) (input `plan-rules`) say.

1. `supersede` is a human command. Unless a draft successor of PLAN-0001 exists (`at-doc list --type transformation-plan`), run `at-task blocker add` asking the human to run `! dist/bin/at-doc supersede PLAN-0001 --revision <n>`, with `n` its current revision; this ends your Run.
2. In the draft, change only the section Groups and the Purpose's mentions of phases: the Groups `p2`, `p2b`, `p3` (P3 - Preflight and ticket waits, linking `phase-3-preflight-and-waits.md`) and `p4` to `p13` in Planned Order, each with the goal, a scope outline, its dependencies and the link to its phase file (input `phases`), taken from the phase files; Before this Plan and Rolling wave stay as they are.
3. Record the edit with `at-doc revise`, check with `at-doc lint`, and `at-doc submit` it; the human approves it with `at-spec approve` after the review of this Task.

## History

- 2026-12-04T09:38:21.712580700Z r1 agent:meta create content — created
