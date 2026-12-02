---
id: T-01M8S4E3E8EKT41A1AC63NMN5T
handle: T-0070
type: task
title: Add the Preflight block and refine to at-task
status: open
revision: 1
created: 2026-12-01T15:44:07.129882200Z
updated: 2026-12-01T15:44:07.129882200Z
author: agent:meta
refs:
  - id: T-01M8S4BCAE4BWZCGY1B28AGWSG
    rel: depends-on
    handle: T-0069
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
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
outputs:
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
---
Build the Preflight block and its Run on the state model of T-0069, as [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 1 to 3, 7 and 10 and [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) items 2 to 4 and 9 decide, as amended by the decision ticket on the Preflight in P3 (input `preflight-in-p3`):

- **The block** `preflight: {template, role, approve: agent | human}` on a Task and in a Group's `defaults`; `template` defaults to `preflight-task`, `approve` to `human` (0120 item 3: a human who wants a Task through fast sets `approve: agent`). No `always` in P3. A Task or Group may set the fields, not remove the block. Command, Update and callable Tasks refuse it on create (exit 5); Instance Tasks take their Loop's.
- **Omitting it**: only the human, with `create --no-preflight` or `update --preflight none` (no `x-agent`), recorded as `preflight: none` and shown by `show`. Turning it on again puts an `open` Task into `draft`. No Group omits it for its Tasks.
- **The default, held back**: the decision ticket makes the Preflight the default of every Task with a prompt, resolved when the Task is read. This Task switches it on only for Tasks that carry a block explicitly (their own or their Group's `defaults`); T-0072 switches it on for every Task with a prompt once its template exists. A Task with a block is created as `draft` with `stage: preflight`.
- **Handing out**: a draft with a Preflight is Ready under the rules of an `open` Task; `next` hands it out and `start` starts the Preflight Run (`in-progress` with `stage: preflight`).
- **Agent Command `refine <task> --revision n`**: changes `description`, `inputs`, `outputs` and `vars` of its own Task, only during that Task's Preflight Run (exit 5 otherwise); History class `content`.
- **The end of a Preflight Run**: `finish` with `stage: preflight` checks no outputs and moves the Task to `open` with `stage: execute`, or to `awaiting-approval` when `refine` changed it under `approve: human`. The Pin it also writes comes with T-0071.
- **Display**: `list` and `find --format md` append the Stage to `state` when it is not Execute (`ready · preflight`, `in-progress · preflight`), and a column `stages` shows `P` for a Task with a Preflight; `list --help` explains it; JSON carries the full block.

Tests: CLI tests in a scratch Workspace for create with and without the block, the refusals, the human-only omission, `refine` inside and outside a Preflight Run, both ends of a Preflight Run, and the `list` output.

## History

- 2026-12-01T15:44:07.094840000Z r1 agent:meta — created
