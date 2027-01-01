---
id: T-01MB9GWT84SSWS6SZHDSNPQ7QR
handle: T-0190
type: task
title: Amending tickets in at-task
status: draft
revision: 1
created: 2027-01-01T21:01:06.695490253Z
updated: 2027-01-01T21:01:06.695490253Z
author: agent:wayfinder
refs:
  - id: T-01MB6XD7VCKMKPPKMN7QPQ4XK5
    rel: depends-on
    handle: T-0189
group: p8
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-8-analysis-at-scale-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0214-*.md
  - name: t0225
    glob: roadmap/ticket/TICKET-0225-*.md
  - name: t0120
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: t0149
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: t0169
    glob: roadmap/ticket/TICKET-0169-*.md
  - name: t0184
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: adr0013
    glob: docs/adr/ADR-0013-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: types/task.schema.json
  - path: prompts/preflight-task.md
  - path: CONTEXT.md
  - path: CLAUDE.md
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
---
Build items 1 to 11 and 15 of [Open tickets that amend a Task's inputs](roadmap/ticket/TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md) (input `t0225`) in `at-task` and `at-prompt-runner`, without the part of item 11 that is the wayfinder skill's, which the Task "Declaring what a ticket amends" builds.

- **The gate** (items 1, 2, 4 and 5): an undecided ticket that directly amends a ticket the Task has as an input, or names by Handle or link in its own description, keeps the Task from being ready until it is triaged; `start` refuses it, `next` stops with exit 10 at its turn with one `triage` entry per ticket that lists all affected Tasks. It holds in every Interaction Mode and with `--group`.
- **Parallel Mode** (item 6): `ready` returns the ready Tasks before the first untriaged one and none after it.
- **The commands** (items 3, 5 and 11): `at-task triage <ticket>` with `--waits`, `--not-waiting` and `--reason`, several Tasks in one write or none; "does not wait" is refused to an Agent. The read-only `at-task affected <ticket>` lists the Tasks item 1 covers, done ones included. `show` displays what was answered.
- **The Preflight Pin** (item 9): it covers the resolved tickets that amend an input. The Prompts of the Task list the amending tickets beside the inputs.
- **Running Tasks** (item 10): `finish` names a ticket that came up meanwhile, the review shows it.
- **`at-prompt-runner`** (item 7): `next` reads the new entry, which has a ticket and several Tasks where the others have one `task`, and hands out no ticket beside it; today it would hand out the first agent-driven ticket any Task awaits. `loop`, its Stop Summary and the human's steps name the triage with its commands.
- **The Prompts** (items 8 and 11): `preflight-task` records which undecided tickets it checked, and has a session that resolves an amending ticket look at the done Tasks with `affected`.
- **Documents** (item 15): a successor of ADR 0013 as a draft for the human to approve; `CONTEXT.md` with Ticket wait, Preflight Pin and the new term Ticket triage; the exit 10 cases in `CLAUDE.md`; the rows of both Tools in `architecture/README.md`.

Settle in the Preflight: how `at-task` reads the `amends` refs and the revision of tickets in-process without reading every ticket for every Task, and by which rules a Preflight Pin written before this Task is read.

Tests: the gate for an input and for a Handle in the description, not for a chain, a `details` ref or a Handle in the Group's description; an open and a claimed ticket; both answers, several Tasks in one call, an Agent refused; asked again after a new question, a new `amends` ref and a new input of the Task, not after a claim or a log entry; no Preflight because of a triage; a stale Pin after a resolution, also of a ticket created and resolved in one go, not after one of the Task's own Runs, a withdrawn or a ruled-out one; `finish` and the review naming the ticket; the stop under `automatic` and with `--group`; an Agent's approval before the stop; `ready` with an untriaged Task in the middle and at the front; a due triage beside an agent-driven awaited ticket in `at-prompt-runner next`; `affected` with a done Task.

When it is done, name in the finish summary that the human now triages Facts from the Legacy Toolchain for T-0176, T-0177 and T-0181; T-0178 waits for it already.

## History

- 2027-01-01T21:01:06.651078712Z r1 agent:wayfinder create content — created
