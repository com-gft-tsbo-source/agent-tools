---
id: T-01M8S4E95854PZPNZSMTSR8ARG
handle: T-0072
type: task
title: Write the preflight-task template and render it by state
status: open
revision: 2
created: 2026-12-01T15:44:12.991664300Z
updated: 2026-12-02T14:19:47.069735500Z
author: agent:meta
refs:
  - id: T-01M8S4E6ASXJM6W9870AEQJ2TX
    rel: depends-on
    handle: T-0071
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: preflight-in-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: execute-template
    glob: prompts/work-on-task.md
  - name: detailing-preflight
    glob: roadmap/ticket/TICKET-0128-*.md
outputs:
  - path: prompts/preflight-task.md
rework: 0
attempts: 0
blockers: []
---
Write the built-in template `preflight-task` and let the Prompt follow the Task's state, as [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 10 and [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 8 decide.

- **`prompts/preflight-task.md`**, codebase-agnostic: the Agent checks the Task against its inputs, the tickets and the code (open points, contradictions with the code or tickets, missing inputs or outputs) and grills the human only on what it finds, following the grilling skill; it changes the Task with `refine` and records decisions with `log`. Under `approve: human` it asks the human to run `! at-task approve <task> --revision n` at the end of the grilling. It finishes the Preflight Run, then starts the Execute Run and continues with the Task's own Prompt, which the template includes: two Runs in one session. The step that finds tickets and sets `awaits` comes with T-0073.
- **`at-template render --task`** renders the template of the current Stage: the block's `template` for a Task that needs a Preflight (`draft` or `in-progress` with `stage: preflight`), the Task's `template` otherwise; `--stage preflight|execute` shows the other. "Work on T-NNNN" stays the only request.
- **Last step: switch the default on**: from now on every Task with a prompt has a Preflight unless `preflight: none` (decision ticket on the Preflight in P3), so an `open` Task without a Pin goes to `draft` on its next hand-out. The remaining P3 Tasks, from T-0073 on, go through the Preflight themselves; check that `at-task next` on this repository hands out T-0073 for a Preflight once this Task is done. Adjust the "Work on T-NNNN" paragraph of `CLAUDE.md` if its wording no longer fits.

Tests: rendering tests of `preflight-task` (Preflight Prompt with the Task's Prompt included, approve hint only under `approve: human`); CLI tests that `render --task` and `start` follow the state and that the default applies to Tasks without a block.

## History

- 2026-12-01T15:44:12.946470900Z r1 agent:meta — created
- 2026-12-02T14:19:47.068230400Z r2 agent:meta update content {inputs} — updated
