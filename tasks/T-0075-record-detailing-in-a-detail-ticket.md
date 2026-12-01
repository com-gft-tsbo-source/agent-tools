---
id: T-01M8S4EHEAHHVYXX662WJ4597S
handle: T-0075
type: task
title: Record Detailing in a Detail ticket
status: open
revision: 1
created: 2026-12-01T15:44:21.480906200Z
updated: 2026-12-01T15:44:21.480906200Z
author: agent:meta
refs:
  - id: T-01M8S4EEVSG33T193ATJ565EV8
    rel: depends-on
    handle: T-0074
group: p3
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
outputs:
  - path: CLAUDE.md
  - path: prompts/work-on-task.md
  - path: prompts/preflight-task.md
rework: 0
attempts: 0
blockers: []
---
Switch the written procedure of Detailing to the kind `detail` of T-0068, as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 10 decides:

- **`CLAUDE.md`**, the "Detail T-NNNN" step 3: detail points go into one ticket of kind `detail` with the Tasks it details in `tasks` and a `details` ref to each decision ticket whose implementation it pins down, created, claimed and resolved in one go; decision points stay a `grilling` ticket with `amends`. Since the Preflight of T-0072 now details a Task when it is handed out, say how the hand-written step relates to it ([Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 9). Update "What comes next" for the `awaits` of T-0073, which `at-task next` now heeds.
- **`prompts/work-on-task.md`**: a ticket that arises during the work (0116 item 7) and the levels name the kind `detail` where they named the interim `grilling` ticket "Detailing …".
- **`prompts/preflight-task.md`**: the Preflight records detail-level findings in a Detail ticket and decision-level ones in a decision ticket, as the grilling skill of T-0074 hands them over.

Check with `at-template render --task` on a Task of this Group that both Prompts render.

## History

- 2026-12-01T15:44:21.433640300Z r1 agent:meta — created
