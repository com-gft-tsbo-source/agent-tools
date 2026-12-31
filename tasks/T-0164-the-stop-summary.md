---
id: T-01MB46V0AK2CRP335K0PAVQ8HZ
handle: T-0164
type: task
title: The Stop Summary
status: done
revision: 11
created: 2026-12-30T19:29:09.463495604Z
updated: 2026-12-31T01:48:50.023796612Z
author: agent:meta
refs:
  - id: T-01MB46TWREKDF6SB01YZMJZHB4
    rel: depends-on
    handle: T-0163
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: input
    handle: TICKET-0198
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: input
    handle: TICKET-0197
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY11ZEHHR16ECMA4XZB
    rel: input
    handle: TICKET-0009
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY16XJ103FQMB73YMTH
    rel: input
    handle: TICKET-0008
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB4T1KX0F6MRE1MNZTQ4BRAC
    rel: input
    handle: TICKET-0205
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4Q90129QXBNSSTZ92D6XH2
    rel: input
    handle: TICKET-0202
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4RF509MBRXRCK4VNFC9KF4
    rel: input
    handle: TICKET-0204
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8VPMYZP3PT3N4DHJEAHSDPJ
    rel: input
    handle: TICKET-0130
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: detailed-by
    handle: TICKET-0198
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB4Q90129QXBNSSTZ92D6XH2
    rel: detailed-by
    handle: TICKET-0202
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4RF509MBRXRCK4VNFC9KF4
    rel: detailed-by
    handle: TICKET-0204
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4T1KX0F6MRE1MNZTQ4BRAC
    rel: detailed-by
    handle: TICKET-0205
    pins:
      preflight:
        revision: 3
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: t0009
    glob: roadmap/ticket/TICKET-0009-*.md
  - name: t0008
    glob: roadmap/ticket/TICKET-0008-*.md
  - name: t-events
    glob: roadmap/ticket/TICKET-0205-*.md
  - name: t0202
    glob: roadmap/ticket/TICKET-0202-*.md
  - name: t0204
    glob: roadmap/ticket/TICKET-0204-*.md
  - name: t0130
    glob: roadmap/ticket/TICKET-0130-*.md
  - name: review
    id: REVIEW-01MB4VFF9YFQ2JPBRVTRQ7QD4A
    min-status: draft
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: prompts/stop-summary.md
rework: 1
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) item 7 (input `t0197`): at every stop of the loop a built-in template turns the stop event into Markdown, what is done, what is blocked and why, and what the human has to do with the commands to run, written to `runs/stop-summary.md`, which each stop replaces. It is no Document and needs no AI. The template can be overridden through the Template Search Path like any other. [TICKET-0009](roadmap/ticket/TICKET-0009-prompt-inventory.md) says what the Stop Summary is for.

How, as its Preflight settled it (C1 to C6):

- `at-prompt-runner` renders the template `stop-summary` itself, with the engine and the Template Search Path of `common`; `{group}` is set by `--group`. The data are `stop` (the stop event's data, `reason`, `at`) and `todo` (one entry per step of the human with its `step` and `commands`); the Tool derives the commands, the template words the steps.
- A Task's item of `waiting-for-human` gets `task-status` and `waits-for` (`AtTaskQueue` drops both today), and `stopped` gets `summary` or, when the file cannot be written, `warnings` (TICKET-0205, input `t-events`).
- An error that ends the loop writes the Stop Summary too, with the cause `error`; a call refused before the loop starts does not.
- Three sections: what is done (Runs and totals), what is blocked and why, what the human has to do, last the command that goes on.

Tests: the text for each kind of stop (Blocker, review, approval, Dialogue, human-driven ticket, Group to create, aborted Run, each limit, done), each command in it one that exists; a second stop replaces the first; a summary that cannot be written is a warning and does not change the exit code. The texts and commands are tested in `assembly`, against the contracts of all Tools, the file end to end in `LoopTest`, an override of the template included.

## Clarifications

### C1 — 2026-12-31T01:04:15.463311230Z preflight [agent, detailing]

**Question**: Which fields does the stop event of at-prompt-runner loop lack for the Stop Summary, and how does it point to the file? [detail]

**Answer**: An item of waiting-for-human for a Task gets task-status (draft, awaiting-approval, awaiting-human or in-review, as at-task next reports it; none for a Blocker) and waits-for (the Handles of the Tasks outside the Group it waits for), in next as well as in loop. The data of stopped gets summary, the path runs/stop-summary.md, or, when it could not be written, warnings, a list with the reason, in its place.

**Why**: Without the status only the wording of reason tells an approval from a review, and waits-for is dropped today (REVIEW-0161). A log line reaches stderr only with --verbose, so the event has to carry the warning. T-0166 builds on the same event.

### C2 — 2026-12-31T01:04:18.204371031Z preflight [agent, detailing]

**Question**: Who renders the Stop Summary, and with which data? [Task]

**Answer**: at-prompt-runner itself, with the template engine and the Template Search Path of common: the template stop-summary, looked up along template.search-path with the placeholder {group} set by --group and no {role}. Its data are stop (the data of the stop event with its reason and the time as at) and todo (one entry per step of the human, with the item's fields, step and commands).

**Why**: at-template render takes structured data only from a file that lands under vars; a new parameter there would widen another Tool for one caller. The lookup is the same class, so an override in the Workspace works as for a Prompt.

### C3 — 2026-12-31T01:04:20.976739759Z preflight [agent, detailing]

**Question**: Where do the commands for the human come from, since at-template lint refuses human commands in the text of a template unless they are written as a hand-off with the prefix ! (TICKET-0130)? [Task]

**Answer**: The Tool derives them from each item and hands them to the template as data (todo.commands and stop.again, the command that goes on); the template only words the steps and places the commands. The rule and the lint stay as they are.

**Why**: The prefix ! is typed in a session of an AI CLI, while the human reads the Stop Summary beside a headless loop and copies the commands into a shell. As data they stay testable against the contracts, and an override of the wording keeps correct commands.

### C4 — 2026-12-31T01:04:23.700512689Z preflight [agent, detailing]

**Question**: Is a Stop Summary also written when the loop ends with an error of next or of the Tool itself, which has no stop event of its own kind? [Task]

**Answer**: Yes, with cause error, the error's text as detail and the Runs held so far. A call refused before the loop starts, such as an unknown Group or a wrong limit, leaves the file alone.

**Why**: The loop has stopped and the human has to act; otherwise the file of an earlier stop would be read as the current one.

### C5 — 2026-12-31T01:04:26.447693050Z preflight [agent, detailing]

**Question**: What does the Stop Summary contain, and does the md output of the events change (REVIEW-0160)? [Task]

**Answer**: Three sections: Done (each Run with title, outcome and reason, and the totals), Blocked (what waits and why), What you have to do (one entry per step with its commands, last the command that goes on). Approvals are not listed. A command that needs a revision has the placeholder <n>, and the command before it shows the revision. The md and text form of the events stays as it is.

**Why**: TICKET-0197 item 7 names these three parts. An approval is a formality, and the stop event does not hold it. The Stop Summary is the readable form of the stop, and its path is in the event; Renderer.event belongs to every streaming Tool.

### C6 — 2026-12-31T01:04:29.226763914Z preflight [agent, detailing]

**Question**: Where are the texts and the commands tested? [Task]

**Answer**: In assembly: a test renders the built-in template for every kind of stop and checks each command line against the contracts of all Tools (command, positionals, flags, required flags); LoopTest checks the file, its replacement, an override and a file that cannot be written end to end.

**Why**: Only assembly has the contracts of all Tools on its class path.

### C7 — 2026-12-31T01:41:38.058562644Z execute [agent, detailing]

**Question**: Does the command that goes on repeat the limits given by flag, or does the text beside it say that they have to be given again (REVIEW-0162, finding 3)? [Task]

**Answer**: The command repeats them, with --group, whatever stopped the loop; limits from the configuration are not written out, since they hold anyway.

**Why**: The human copies the command, so a text beside it is easily missed; no field of the stop event is needed for it.

## History

- 2026-12-30T19:29:09.396628095Z r1 agent:meta create content — created
- 2026-12-31T01:01:38.503451802Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T01:04:15.463311230Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-31T01:04:18.204371031Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-31T01:04:20.976739759Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-31T01:04:23.700512689Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-31T01:04:26.447693050Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-31T01:04:29.226763914Z agent:coder log lifecycle — decision C6 [agent, detailing]
- 2026-12-31T01:04:52.472427828Z agent:coder log lifecycle — recorded in TICKET-0205: C1, C4
- 2026-12-31T01:04:58.110470788Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-31T01:05:02.397726396Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Settled how the Stop Summary is rendered, which fields the stop event lacks for it and where its commands come from (C1 to C6, TICKET-0205); description and inputs completed; waiting for approval
- 2026-12-31T01:05:05.514918259Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T01:06:41.631820233Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T01:20:46.858326277Z agent:coder log lifecycle — Built StopSummary, HumanSteps and prompts/stop-summary.md, the fields task-status, waits-for, summary and warnings, help text, tools/CLAUDE.md; full mvn verify green: 2503 tests, 0 failures, 1 skipped, 274 s
- 2026-12-31T01:20:53.388747133Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Every stop of the loop, an error included, writes runs/stop-summary.md from the template stop-summary. Beyond the outputs look at domain/HumanSteps.java (the commands), usecase/StopSummary.java, the new fields task-status and waits-for in next and loop and summary or warnings in stopped (TICKET-0205), StopSummaryTest and LoopTest in assembly, and the wording of the template; waiting for review
- 2026-12-31T01:30:11.750701200Z r8 agent:reviewer [in-review → open] review submit lifecycle — changes requested in REVIEW-0162
- 2026-12-31T01:31:07.750741959Z r9 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T01:41:38.058562644Z agent:coder log lifecycle — decision C7 [agent, detailing]
- 2026-12-31T01:41:42.105879297Z agent:coder log lifecycle — Reworked after REVIEW-0162, findings 1, 2, 3 and 6 each with tests that failed before the fix; the printed commands run in scratch Workspaces; full mvn verify green: 2504 tests, 0 failures, 1 skipped, 277 s; template, task and roadmap lint clean
- 2026-12-31T01:41:49.492400178Z r10 agent:coder [in-progress → in-review] finish lifecycle — finished: Settled REVIEW-0162. 1: the command for a Group's Detail Task has --template work-on-task and --review human; LoopTest runs the printed commands and the next loop holds its Run. 2: the steps ticket and agent-ticket say that run --ticket needs a Prompt Template, and agent-ticket also offers show, claim and resolve. 3: the command that goes on repeats the limits given by flag, at every stop (C7). 4 and 5: no objection, unchanged. 6: the lead sentence no longer repeats the error's text, and the contract is rewrapped. Beyond the outputs look at HumanSteps, LoopLimits.values, StopSummary.Call, and StopSummaryTest and LoopTest in assembly; waiting for review
- 2026-12-31T01:48:50.021651119Z r11 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0163
