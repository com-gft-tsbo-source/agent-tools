---
id: T-01MB9GWT84SSWS6SZHDSNPQ7QR
handle: T-0190
type: task
title: Amending tickets in at-task
status: done
revision: 8
created: 2027-01-01T21:01:06.695490253Z
updated: 2027-01-01T21:59:09.486807931Z
author: agent:wayfinder
refs:
  - id: T-01MB6XD7VCKMKPPKMN7QPQ4XK5
    rel: depends-on
    handle: T-0189
  - id: TICKET-01MB6B2GFDAVHEREDW6PJ3STCX
    rel: input
    handle: TICKET-0214
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB9FNN289HZBFMDC2YBCMX4R
    rel: input
    handle: TICKET-0225
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: input
    handle: TICKET-0149
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
    rel: input
    handle: TICKET-0169
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: input
    handle: TICKET-0184
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: ADR-01MB1JP5HGB855T8DPFZ5DCQEJ
    rel: input
    handle: ADR-0013
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB9HF02VVR4Z6AGD9WDJJKYS
    rel: input
    handle: TICKET-0226
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M902NHVQPGNPR7HS5NX0W1M2
    rel: input
    handle: TICKET-0137
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAKSQVGSTN5QVAZKFEW2NC8P
    rel: input
    handle: TICKET-0161
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB0FH93TA6ECR3C9RH7B41X9
    rel: input
    handle: TICKET-0176
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: input
    handle: TICKET-0197
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4JN34WEZ1MZPCJ1XY8201E
    rel: input
    handle: TICKET-0199
    via:
      - glob
    pins:
      preflight:
        revision: 3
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
  - name: t0226
    glob: roadmap/ticket/TICKET-0226-*.md
  - name: t0137
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: t0161
    glob: roadmap/ticket/TICKET-0161-*.md
  - name: t0176
    glob: roadmap/ticket/TICKET-0176-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: t0199
    glob: roadmap/ticket/TICKET-0199-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: types/task.schema.json
  - path: prompts/preflight-task.md
  - path: CONTEXT.md
  - path: CLAUDE.md
  - path: architecture/README.md
  - path: prompts/work-on-task.md
  - path: prompts/review-task.md
  - path: prompts/stop-summary.md
  - type: adr
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build [Amending tickets in the Preflight Pin](roadmap/ticket/TICKET-0226-amending-tickets-in-the-preflight-pin.md) (input `t0226`) and items 1 to 11 and 15 of [Open tickets that amend a Task's inputs](roadmap/ticket/TICKET-0225-open-tickets-that-amend-a-task-s-inputs.md) (input `t0225`) in `at-task` and `at-prompt-runner`, without the part of item 11 that is the wayfinder skill's, which the Task "Declaring what a ticket amends" builds.

- **The gate** (items 1, 2, 4 and 5): an undecided ticket that directly amends a ticket the Task has as an input, or names by Handle or link in its own description, keeps the Task from being ready until it is triaged; `start` refuses it, `next` stops with exit 10 at its turn with one `triage` entry per ticket that lists all affected Tasks. It holds in every Interaction Mode and with `--group`. It is a Task's turn when only the missing triage keeps it from being ready; one that also waits for something else is passed over, and one that already waits for the ticket (`awaits`, a matching input, an open Blocker) needs no triage. The stop has one entry per ticket that holds this Task, each with all not-done Tasks still untriaged for it, those of other Groups and those running or in review included.
- **Parallel Mode** (item 6): `ready` returns the ready Tasks before the first untriaged one and none after it.
- **The commands** (items 3, 5 and 11): `at-task triage <ticket>` with `--waits`, `--not-waiting` and `--reason`, several Tasks in one write or none; "does not wait" is refused to an Agent. The read-only `at-task affected <ticket>` lists the Tasks item 1 covers, done ones included. `show` displays what was answered. `--reason` is required with `--not-waiting` and optional with `--waits`, which an Agent may use, also for several Tasks. `triage` takes every affected not-done Task, running ones included, and refuses the whole call when the ticket is decided or a Task is not affected. A later `--waits` replaces "does not wait"; `--not-waiting` removes the `awaits`. "Does not wait" is stored with the ticket, its revision, the tickets it amended then, the Task's inputs concerned and the reason. `affected` shows each Task's status, the amended inputs and the answer (waits, does not wait, open).
- **The Preflight Pin** (item 9): it covers the resolved tickets that amend an input, on `amended-by` refs under the policy `v3`, and reads older Pins as `t0226` says. The Prompts of the Task list beside the inputs all resolved amending tickets, one line each with title, path and the input they amend, and the undecided ones answered "does not wait" with the reason.
- **Running Tasks** (item 10): `finish` names a ticket that came up meanwhile, the review shows it.
- **`at-prompt-runner`** (item 7): `next` reads the new entry, which has a ticket and several Tasks where the others have one `task`, and hands out no ticket beside it; today it would hand out the first agent-driven ticket any Task awaits. `loop`, its Stop Summary and the human's steps name the triage with its commands.
- **The Prompts** (items 8 and 11): `preflight-task` records which undecided tickets it checked, adds a decision ticket it resolved that amends an input to the Task's inputs, and has a session that resolves an amending ticket look at the done Tasks with `affected`.
- **Documents** (item 15): a successor of ADR 0013 as a draft for the human to approve; `CONTEXT.md` with Ticket wait, Preflight Pin and the new term Ticket triage; the exit 10 cases in `CLAUDE.md`; the rows of both Tools in `architecture/README.md`.

**Reading the tickets**: one `at-roadmap list` call per invocation with the refs, revision and resolution time of all tickets, answered from the index as the lookup of Detail tickets is. A ticket's body is read only when a "does not wait" answer exists and the ticket's revision moved since, or to tell whether one of the Task's own Runs wrote the ticket.

Tests: the gate for an input and for a Handle in the description, not for a chain, a `details` ref or a Handle in the Group's description; an open and a claimed ticket; both answers, several Tasks in one call, an Agent refused; asked again after a new question, a new `amends` ref and a new input of the Task, not after a claim or a log entry; no Preflight because of a triage; a stale Pin after a resolution, also of a ticket created and resolved in one go, not after one of the Task's own Runs, a withdrawn or a ruled-out one, nor one the Pin covers as an input or through `awaits`; a `v2` Pin with an amending ticket resolved before and one resolved after its Preflight; a Task that waits for something else too passed over; `--waits` after "does not wait" and the other way round; a decided ticket and an unaffected Task refused with nothing written; `finish` and the review naming the ticket; the stop under `automatic` and with `--group`; an Agent's approval before the stop; `ready` with an untriaged Task in the middle and at the front; a due triage beside an agent-driven awaited ticket in `at-prompt-runner next`; `affected` with a done Task.

When it is done, name in the finish summary that the human now triages Facts from the Legacy Toolchain for T-0176, T-0177 and T-0181; T-0178 waits for it already.

## Clarifications

### C1 — 2027-01-01T21:10:14.962977295Z preflight [agent, grilling]

**Question**: How does at-task learn what amends what without opening every ticket for every Task? [Task]

**Answer**: One at-roadmap list call per invocation with the refs, revision and resolution time of all tickets, answered from the index as the lookup of Detail tickets is. A ticket's body is read only when a "does not wait" answer exists and the ticket's revision moved since, or to tell whether one of the Task's own Runs wrote the ticket.

**Why**: One call however many Tasks and tickets there are.

### C2 — 2027-01-01T21:10:17.924833715Z preflight [agent, grilling]

**Question**: Where does the Preflight Pin keep the resolved amending tickets? [decision]

**Answer**: On a new tool-owned ref amended-by, one per resolved amending ticket, under the new comparison rules v3.

**Why**: A mere point in time would miss a ticket resolved earlier on another branch and merged afterwards.

### C3 — 2027-01-01T21:10:21.033475524Z preflight [agent, grilling]

**Question**: By which rules is a Pin of v1 or v2, which holds no amending tickets, read? [decision]

**Answer**: Only an amending ticket resolved after the Preflight that wrote the Pin makes it stale; the next Preflight writes v3; no migration.

**Why**: Read strictly, every open Task with an amended input would go back to its Preflight once, even for tickets resolved long ago.

### C4 — 2027-01-01T21:10:24.452257778Z preflight [agent, grilling]

**Question**: How is a ticket decided in the Task's own Preflight session recognised, when the session has no Run handle? [decision]

**Answer**: An amending ticket the Pin already covers as an input or through awaits counts as known, and the preflight-task Prompt tells the Agent to add such a decision ticket to the Task's inputs. In an Execute session without a Run the gap stays: rework then brings one extra Preflight.

**Why**: It is how a Detail ticket of the session is handled already.

### C5 — 2027-01-01T21:10:27.462613079Z preflight [agent, grilling]

**Question**: When has a Task's turn come, and what does the stop list? [Task]

**Answer**: It is its turn when only the missing triage keeps it from being ready; one that also waits for something else is passed over. A Task that already waits for the ticket (awaits, a matching input, an open Blocker) needs no triage. One entry per ticket that holds this Task, each with all not-done Tasks still untriaged for it, those of other Groups and running or in review included.

**Why**: So one triage covers them all.

### C6 — 2027-01-01T21:10:30.493329237Z preflight [agent, grilling]

**Question**: What are the details of triage and affected? [Task]

**Answer**: --reason is required with --not-waiting, optional with --waits. An Agent may use --waits, also for several Tasks. triage takes every affected not-done Task, running ones included, and refuses the whole call when the ticket is decided or a Task is not affected. A later --waits replaces "does not wait"; --not-waiting removes the awaits. "Does not wait" is stored with the ticket, its revision, the tickets it amended then, the Task's inputs concerned and the reason. affected shows each Task's status, the amended inputs and the answer (waits, does not wait, open).

**Why**: Waiting is the safe side, so an Agent may choose it.

### C7 — 2027-01-01T21:10:33.786219576Z preflight [agent, grilling]

**Question**: Which amending tickets does the Prompt list beside the inputs? [Task]

**Answer**: All resolved ones, one line each with title, path and the input they amend, and the undecided ones answered "does not wait" with the reason.

**Why**: The Agent then knows that a decision is pending.

### C8 — 2027-01-01T21:10:36.853547501Z preflight [agent, grilling]

**Question**: Which inputs and outputs does T-0190 lack? [Task]

**Answer**: Inputs: TICKET-0137, 0161, 0176 and 0199 (own Runs, what start observes) and TICKET-0197 (the loop, Parallel Mode). Outputs: the ADR draft, prompts/work-on-task.md, prompts/review-task.md and prompts/stop-summary.md.

**Why**: The work builds on these tickets and changes these files.

## History

- 2027-01-01T21:01:06.651078712Z r1 agent:wayfinder create content — created
- 2027-01-01T21:05:07.688080672Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2027-01-01T21:10:14.962977295Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2027-01-01T21:10:17.924833715Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2027-01-01T21:10:21.033475524Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2027-01-01T21:10:24.452257778Z agent:coder log lifecycle — decision C4 [agent, grilling]
- 2027-01-01T21:10:27.462613079Z agent:coder log lifecycle — decision C5 [agent, grilling]
- 2027-01-01T21:10:30.493329237Z agent:coder log lifecycle — decision C6 [agent, grilling]
- 2027-01-01T21:10:33.786219576Z agent:coder log lifecycle — decision C7 [agent, grilling]
- 2027-01-01T21:10:36.853547501Z agent:coder log lifecycle — decision C8 [agent, grilling]
- 2027-01-01T21:11:27.117538789Z r3 agent:coder refine content {description, inputs, outputs} — refined
- 2027-01-01T21:11:29.978149446Z agent:coder log lifecycle — recorded in TICKET-0226: C2, C3, C4
- 2027-01-01T21:11:33.788720645Z agent:coder log lifecycle — Preflight: checked the undecided tickets TICKET-0056, 0105, 0163, 0166, 0177, 0178, 0179, 0180, 0207, 0219, 0221, 0223 and 0224; none provides input to this Task
- 2027-01-01T21:11:39.404028689Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Settled how tickets are read, the Pin on amending tickets (TICKET-0226), the turn and content of the stop, and the details of triage, affected and the Prompts; completed description, inputs and outputs.; waiting for approval
- 2027-01-01T21:14:25.210879124Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2027-01-01T21:14:46.377283125Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2027-01-01T21:32:12.952892820Z agent:coder log lifecycle — Built: gate, triage, affected, Pin v3, prompt-runner stop, Prompts; documents and the ADR draft follow
- 2027-01-01T21:49:24.678291025Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Built the ticket triage (at-task triage and affected, the stop of next, ready and start, and of at-prompt-runner), the amended-by refs under the Pin policy v3, the Prompts, documents and ADR-0014 as a draft for the human to approve; full mvn verify green. The human now has to triage TICKET-0221 (Facts from the Legacy Toolchain) for T-0176, T-0177 and T-0181, and also for T-0186, whose description names TICKET-0210; T-0178 waits for it already. For the reviewer beyond the outputs: DocumentStore.updateAll (several Documents all or none) and TextFiles.matcher in common; Iteration.advance runs no Set or Loop behind a Task to triage; callable Tasks and Quality checks are never asked about; a Task that has the amending ticket itself as an input cannot be answered with --not-waiting; waiting for review
- 2027-01-01T21:59:09.486408209Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0178
