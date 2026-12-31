---
id: T-01MB46TRPZD24YXAJE1BHCQC9C
handle: T-0162
type: task
title: The loop of at-prompt-runner
status: done
revision: 8
created: 2026-12-30T19:29:01.668403522Z
updated: 2026-12-31T00:34:42.740894194Z
author: agent:meta
refs:
  - id: T-01MB46TM3WBDR03JQMFW1PN7CB
    rel: depends-on
    handle: T-0161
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
  - id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
    rel: input
    handle: TICKET-0169
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: input
    handle: TICKET-0013
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: input
    handle: TICKET-0155
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY114FAAGFYNH0W3WTX
    rel: input
    handle: TICKET-0005
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB4Q8CJYA7PW2XGM24ZRNGT5
    rel: input
    handle: TICKET-0201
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
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: detailed-by
    handle: TICKET-0198
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB4MQQ7YDSP086PNKSGQ45GQ
    rel: detailed-by
    handle: TICKET-0200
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
  - name: t0169
    glob: roadmap/ticket/TICKET-0169-*.md
  - name: t0013
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: t0155
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: t0005
    glob: roadmap/ticket/TICKET-0005-*.md
  - name: t0201
    glob: roadmap/ticket/TICKET-0201-*.md
  - name: t0202
    glob: roadmap/ticket/TICKET-0202-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build `at-prompt-runner loop` as [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) items 1, 2, 4 and 6 (input `t0197`) decide: one step for each kind of item `next` hands out ([TICKET-0169](roadmap/ticket/TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md)), the stops with their exit codes, going on after a failed Run and stopping after an aborted one ([TICKET-0013](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md)), the events in the stream form of [TICKET-0005](roadmap/ticket/TICKET-0005-cli-conventions.md) item 5 with the final `stopped`. Limits, `--group`, the Stop Summary and `--parallel` come in later Tasks.

Tests, with the `stub` adapter in a scratch Workspace: Preflight, approval, Execute and review of a Task without the human through to exit 11; an agent-driven ticket; a stop at a Blocker, at a human's review, at a human-driven ticket and at a Group to create (exit 10); a failed Run retried up to its Blocker; an AI CLI that cannot be started stops at once (exit 10); the usage limit (exit 13); Ctrl-C (exit 130); a Task changed between `next` and `start`. Check that no input can make the loop repeat a step forever without counting an attempt.

The bound on repeated steps and the refused steps are in [TICKET-0201](roadmap/ticket/TICKET-0201-the-loop-s-bound-on-repeated-steps.md) (input `t0201`), the fields of the events in [TICKET-0202](roadmap/ticket/TICKET-0202-detailing-the-events-of-the-loop.md) (input `t0202`). In `tools/common` the dispatcher lets a streaming operation end by itself on Ctrl-C, so that `stopped` stays the last line and holds the Runs (C4). Further tests: a ticket whose Run fails each time stops at the bound; a review Prompt that does not render stops at the second refusal. Update `tools/CLAUDE.md`.

## Clarifications

### C1 — 2026-12-31T00:15:39.608742013Z preflight [agent, detailing]

**Question**: What keeps the loop from repeating a step forever where at-task counts no attempt: a ticket whose Run keeps failing (at-roadmap counts none), a Preflight that finishes and is due again, or attempts set back to 0 by a Preflight in between? [decision]

**Answer**: The loop itself counts how often it did each step in this call: a ticket, or a Task with its Stage or action. When next hands out a ticket already run task.attempts-limit + 1 times, or a step of a Task already done (task.attempts-limit + 1) x (task.rework-limit + 1) times, the loop stops with exit 10 and names the step, without doing it again. A new call counts anew.

**Why**: The phase file's done-when 7 asks for it, and TICKET-0197 item 4 relies on a count that exists only for Tasks. The bound for a Task is the most at-task itself allows before it raises a Blocker, so no orderly course is cut short, and with a finite number of Tasks and tickets the loop always ends. Rejected: an attempts counter in at-roadmap (changes the store), stopping at the first failed ticket Run (contradicts 'goes on after a failed Run').

### C2 — 2026-12-31T00:15:43.479082160Z preflight [agent, detailing]

**Question**: What does the loop do when a step is refused before a Run is held (the Task changed between next and start, its Prompt does not render, a wrong run-timeout)? [decision]

**Answer**: It asks next again, without telling a change from another refusal. When the same step is refused again and no other step was done in between, it stops with exit 10 and the refusal as the reason. A failure after the Run has started is an aborted Run and stops at once. An error of next itself ends the loop as an error with its own exit code.

**Why**: TICKET-0197 item 2 asks next again after a change, but a review Prompt that does not render is handed out again each time, so one retry is the limit. The exit codes of the refusals do not tell a change from a lasting fault reliably.

### C3 — 2026-12-31T00:15:47.239023343Z preflight [agent, detailing]

**Question**: Which fields do the events have, so that the Stop Summary, the limits and Parallel Mode can build on them? [detail]

**Answer**: run-started: {run, task or ticket, stage, title}. run-ended: what run answers, plus title, duration-ms, and tokens and cost-usd when reported. approved: {task, title, task-status}. stopped: the reason beside data {cause, detail, what next reported as it is (waiting-for-human, running, claimed, …), runs (the data of each run-ended), totals {runs, duration-ms, tokens, cost-usd}}; cause is next, group, aborted-run, repeated, refused or interrupted; detail is one sentence. A Group to create is the one item of waiting-for-human, with driver human. totals.duration-ms is how long the loop ran, not the sum of the Runs. An error's problem has runs and totals too.

**Why**: TICKET-0197 item 6 names the contents, not the fields. next's data stays flat, as next prints it, so a reader needs one shape; cause tells the kinds of stop apart that share exit 10.

### C4 — 2026-12-31T00:15:50.844795604Z preflight [agent, detailing]

**Question**: How does stopped stay the last line and hold the Runs on Ctrl-C, when the dispatcher writes stopped (interrupted) at once, without data? [Task]

**Answer**: StopReason gets INTERRUPTED (exit 130) and InvocationContext a method with which a streaming operation says that it ends by itself when interrupted; the dispatcher's shutdown hook then waits for it, at most 60 seconds, before it writes a bare stopped. Other streaming operations stay as they are. ShutdownInterruption.guard may be nested, since the loop guards the whole call and run each Run.

**Why**: The Run has to be released and recorded first, and its run-ended would be dropped after an early stopped. Rejected: a stopped without data on Ctrl-C, which contradicts TICKET-0197 item 6.

### C5 — 2026-12-31T00:15:54.635029780Z preflight [agent, detailing]

**Question**: The Agent's approval is called by the loop with the caller's author, possibly a human's: how is it kept to approvals an Agent may give? [Task]

**Answer**: The loop reads the Task right before and approves only when it is still awaiting-approval and its interaction.human is false, with the revision read; otherwise the step counts as refused and next is asked again. The author is the loop's caller, as for start and review claim.

**Why**: at-task checks this only for an Agent as author, so a mode changed between next and approve could else pass a step of the human's.

### C6 — 2026-12-31T00:15:58.242447852Z preflight [agent, detailing]

**Question**: How do tests give each Run of one loop its own scripted Agent? [Task]

**Answer**: The argument of the stub adapter may be a directory: the stub then replays <Run>.json in it (e.g. RUN-0002.json), else default.json.

**Why**: One script for all Runs cannot tell a Preflight from a review, and rewriting the script between Runs is not possible in one process.

## History

- 2026-12-30T19:29:01.608443108Z r1 agent:meta create content — created
- 2026-12-31T00:15:39.608742013Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-31T00:15:43.479082160Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-31T00:15:47.239023343Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-31T00:15:50.844795604Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-31T00:15:54.635029780Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-31T00:15:58.242447852Z agent:coder log lifecycle — decision C6 [agent, detailing]
- 2026-12-31T00:16:37.169019228Z agent:coder log lifecycle — recorded in TICKET-0201: C1, C2; in TICKET-0202: C3, C6
- 2026-12-31T00:16:54.848590984Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T00:16:59.704908670Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-31T00:17:03.925109723Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled the bound on repeated and refused steps (TICKET-0201), the fields of the events (TICKET-0202) and the end on Ctrl-C (C4), and added them to the description and inputs.; waiting for approval
- 2026-12-31T00:17:06.653195601Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T00:17:18.795359132Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T00:22:45.921900284Z agent:coder log lifecycle — Built RunLoop, the contract of loop, the end on Ctrl-C in the dispatcher, the stub's script directory; RunLoopTest and LoopTest cover the steps and stops
- 2026-12-31T00:27:38.825777207Z agent:coder log lifecycle — Full mvn verify green (2433 tests, 0 failures, 1 skipped, 4:04 min); SIGINT to the whole process group checked by hand in a scratch Workspace: exit 130, stopped last with the Run
- 2026-12-31T00:27:45.178550110Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-prompt-runner loop repeats next and one step until a stop, with its events and exit codes; its own bounds end what nothing else counts (TICKET-0201). Beyond the outputs a reviewer should look at usecase/RunLoop, the Ctrl-C change of the shared dispatcher (Cli, StopReason, InvocationContext.endsWhenInterrupted), the nested guard in ShutdownInterruption, AtTaskTasks.approve (the History names the loop's caller as author of the approval) and assembly LoopTest.; waiting for review
- 2026-12-31T00:34:42.738967472Z r8 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0160
