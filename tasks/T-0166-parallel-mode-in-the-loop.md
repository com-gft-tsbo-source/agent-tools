---
id: T-01MB46V78C8D2A1Y169R9S0GEV
handle: T-0166
type: task
title: Parallel Mode in the loop
status: done
revision: 8
created: 2026-12-30T19:29:16.560696149Z
updated: 2026-12-31T02:45:38.566570108Z
author: agent:meta
refs:
  - id: T-01MB46V3P2ABQQWSDW0P9H0QGW
    rel: depends-on
    handle: T-0165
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
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: input
    handle: TICKET-0013
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MAQN9PJB95ETHDVTSJDET4QQ
    rel: input
    handle: TICKET-0168
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4MQQ7YDSP086PNKSGQ45GQ
    rel: input
    handle: TICKET-0200
    via:
      - glob
    pins:
      preflight:
        revision: 3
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
  - id: TICKET-01MB4RF3QKGZ4JM7QV97GKS0AN
    rel: input
    handle: TICKET-0203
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
  - id: TICKET-01MB4T1KX0F6MRE1MNZTQ4BRAC
    rel: input
    handle: TICKET-0205
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB4WQ3KD6RVBHDH78DFCK69B
    rel: input
    handle: TICKET-0206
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
  - id: TICKET-01MB4WQ3KD6RVBHDH78DFCK69B
    rel: detailed-by
    handle: TICKET-0206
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
  - name: t0013
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: t0168
    glob: roadmap/ticket/TICKET-0168-*.md
  - name: t0200
    glob: roadmap/ticket/TICKET-0200-*.md
  - name: t0201
    glob: roadmap/ticket/TICKET-0201-*.md
  - name: t0202
    glob: roadmap/ticket/TICKET-0202-*.md
  - name: t0203
    glob: roadmap/ticket/TICKET-0203-*.md
  - name: t0204
    glob: roadmap/ticket/TICKET-0204-*.md
  - name: t0205
    glob: roadmap/ticket/TICKET-0205-*.md
  - name: t0206
    glob: roadmap/ticket/TICKET-0206-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: CONTEXT.md
  - path: architecture/README.md
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build `loop --parallel <n>` as [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) items 9, 10, 12 and 13 (input `t0197`) decide, on `at-task ready` ([TICKET-0206](roadmap/ticket/TICKET-0206-detailing-the-set-at-task-ready-returns.md), input `t0206`): the grant for one call, refused for an Agent as author; up to `n` Runs of Tasks at once, a free place filled when a Run ends; a ticket and an Execute Run without declared outputs alone; on a stop nothing new starts and the active Runs finish; Ctrl-C ends them all and releases their Tasks. The help text names the risk of the shared working tree. The Clarifications C1 to C6 settle what the loop asks (C1), a Task that `start` sends back or refuses and one without outputs (C2), the values of the flag (C3), which stop is reported (C4), one thread at a time for the runner's own work (C5) and a search for a glob while files vanish (C6).

It builds on `usecase.RunLoop`, `NextUp`, `RunTask` and `RunTicket` of `tools/prompt-runner`; the events and limits stay as [TICKET-0202](roadmap/ticket/TICKET-0202-detailing-the-events-of-the-loop.md), [TICKET-0204](roadmap/ticket/TICKET-0204-detailing-the-limits-of-the-loop.md) and [TICKET-0205](roadmap/ticket/TICKET-0205-detailing-the-stop-event-for-the-stop-su.md) say, and without the flag the loop behaves as before. Bring the row of the prompt-runner in `architecture/README.md` and in `tools/CLAUDE.md` and the term Parallel Mode in `CONTEXT.md` up to date.

Tests, with the `stub` adapter: two Runs overlap in time and never more than `n`; overlapping outputs, a ticket and a Task without outputs are not run beside others; a Task whose preconditions changed since its Preflight; a Blocker, an aborted Run and a limit while another Run is active; Ctrl-C with two active Runs; the Run records and the stop event complete and in order; `--group` with `--parallel`; the refusal for an Agent and for a wrong value; the loop from Preflight through review to exit 11 with `--parallel 2`. Tests must not depend on timing: they synchronise on events or files, not on sleeps.

## Clarifications

### C1 — 2026-12-31T02:13:30.990885999Z [agent, detailing]

**Question**: What does the loop ask in Parallel Mode, and when? [Task]

**Answer**: With more than one place it asks at-task ready (with --group) in place of at-task next, and otherwise goes through the order of at-prompt-runner next. It asks anew before each step and takes the first thing returned, until every place is taken or nothing more is returned: an approval is given at once, a review or Ready Task gets a place. When nothing can be started while Runs are active, whatever the answer is (a Blocker, a ticket, a Group to create, exit 11 or 14), it waits for the next Run to end and asks again; only an answer given while no Run is active starts a ticket or stops the loop. A Blocker resolved while the last Runs finish therefore stops nothing.

**Why**: TICKET-0206 makes ready the authority on what can run together; asking before each start keeps the answer fresh, so that a Blocker raised meanwhile is seen, and overlapping outputs, a claimed review and a Task without declared outputs need no second rule in the loop. TICKET-0197 items 10 and 12 want a ticket and the stop only once no Run is active.

### C2 — 2026-12-31T02:13:35.106273913Z [agent, detailing]

**Question**: What becomes of a Task that ready returns but start sends back or refuses, and of one without declared outputs that is skipped while others run? [Task]

**Answer**: A stale Preflight Pin sends the Task to its Preflight, which RunTask starts in the same step, so the place is used for that Preflight Run; the events name its real Stage. Any other refusal counts as in the loop without --parallel: ask again, and the second refusal of the same step without another step done in between stops the loop, here once the active Runs have ended. A Task without declared outputs runs after the other work that is ready, whatever its Planned Order; the loop does not hold places free for it, and the help text says so.

**Why**: Both follow from TICKET-0201 item 2 and TICKET-0206 item 3; keeping places free would cost more than the order gains, and the Task List is finite, so the Task does get its turn.

### C3 — 2026-12-31T02:13:39.353978877Z [agent, detailing]

**Question**: Which values does --parallel take, and who is refused? [Task]

**Answer**: A whole number above 0; another value is exit 2, and 1 is the loop without the flag. With an author agent:… every --parallel is refused with exit 5 before anything is started or written. prompt-runner.loop in the configuration refuses a key parallel as it refuses every unknown one. The command that goes on in the Stop Summary leaves --parallel out.

**Why**: TICKET-0197 item 9 grants it for one call and never by accident, which a command to copy that repeats it would undo.

### C4 — 2026-12-31T02:13:43.588148662Z [agent, detailing]

**Question**: Which stop does the loop report when several things happen while Runs are active? [Task]

**Answer**: The first one that ended it (an aborted Run, a step refused or repeated, an error of next or of the Tool), except that Ctrl-C comes before every stop, though not before an error. Its exit code stays whatever the Runs that finish afterwards do; all of them are in runs, in the order in which they ended. When a Run of the call ended blocked, a stop at an aborted Run or at a step refused or repeated also has what next reports, so that the Blocker is in waiting-for-human and in the Stop Summary. A limit is no stop of its own while Runs are active: it keeps new Runs from starting, active Runs count for max-runs, approvals are still given, and once no Run is active next is asked as before, so that exit 11 or a Blocker comes before the limit.

**Why**: TICKET-0197 item 12 lets the active Runs finish and reports them all; TICKET-0204 item 1 puts a stop of next before a limit. Without the Blocker in the data the Stop Summary would not say what is blocked and why (item 7), which could not happen while one Run at a time was held.

### C5 — 2026-12-31T02:13:47.638849097Z [agent, detailing]

**Question**: May several Runs call the other Tools in the prompt-runner's JVM at the same time? [Task]

**Answer**: No: what the prompt-runner does itself (asking, approving, starting, judging, releasing, recording) is done by one thread at a time, and only the wait for the Agent's process or the command is done side by side. On Ctrl-C the processes of all active Runs are ended at the same time, then the Runs are released and recorded one after another.

**Why**: The in-process calls and the store of the Run records are written for one thread, the work between two Agents takes moments, and events stay in order. Ending the processes one after another could take longer than the time the JVM is given to end.

### C6 — 2026-12-31T02:13:51.721390392Z [agent, detailing]

**Question**: What happens when an Agent deletes files while another command searches the Workspace for an input glob? [Task]

**Answer**: A file or directory that vanishes during the search is left out, as if it had been deleted before; NioTextFiles.glob in common is changed so.

**Why**: ready, start and finish search the whole Workspace for globs, and in Parallel Mode another Agent's build deletes directories meanwhile; today that is an internal error, which would end the loop.

### C7 — 2026-12-31T02:21:29.783743848Z execute [agent, detailing]

**Question**: When does a Run stop holding other Runs back: when its Agent calls finish, or when the Run has ended? [Task]

**Answer**: When the Run has ended. at-task takes a Task for running only until finish, review submit or a Blocker, while its Agent's process may still be at work. So the loop starts no further Run while an active Run no longer holds its Task, and never one of a Task that has an active Run; it waits for that Run to end and asks again. Other places stay free for these moments.

**Why**: TICKET-0197 item 10 asks again when a Run ends, and item 13 wants overlapping outputs and Tasks without declared outputs kept apart by Run; without it a review could start while the Agent of the Execute Run still writes. An end-to-end test showed it.

## History

- 2026-12-30T19:29:16.513206567Z r1 agent:meta create content — created
- 2026-12-31T02:09:10.231897273Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T02:12:59.637178658Z r3 agent:coder refine content {inputs, outputs, description} — refined
- 2026-12-31T02:13:04.353442706Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Settled what the loop asks and starts in Parallel Mode, which stop it reports, the values of --parallel, one thread at a time for the runner's own work and globs over vanishing files (C1 to C6); added the tickets it builds on as inputs and two documentation outputs.; waiting for approval
- 2026-12-31T02:13:30.990885999Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-31T02:13:35.106273913Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-31T02:13:39.353978877Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-31T02:13:43.588148662Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-31T02:13:47.638849097Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-31T02:13:51.721390392Z agent:coder log lifecycle — decision C6 [agent, detailing]
- 2026-12-31T02:13:56.118493110Z agent:coder log lifecycle — C1 to C6 were decided in the Preflight Run and are recorded only after its finish: the first calls to log were refused for a wrong flag
- 2026-12-31T02:14:00.160983864Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T02:14:14.966299595Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T02:21:29.783743848Z agent:coder log lifecycle — decision C7 [agent, detailing]
- 2026-12-31T02:21:33.853614331Z agent:coder log lifecycle — Built the loop with several places, Turn, --parallel, the glob search over vanishing files and their tests; next: C7, the documentation, repeated test runs
- 2026-12-31T02:32:11.187489943Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: loop --parallel <n> holds up to n Runs of Tasks at once, chosen by at-task ready, lets the active Runs finish on a stop and is refused for an Agent. Look beyond the outputs at RunLoop (rewritten around places and a queue of ended Runs; also the loop without the flag), Turn (one thread at a time for the runner's own work), C7 (nothing starts while an Agent is still on after its finish), NioTextFiles.glob in common (skips what vanishes during the search), ShutdownInterruption (ends the processes side by side), HumanSteps (each aborted Run) and LoopFixture, split from LoopTest.; waiting for review
- 2026-12-31T02:45:38.564602518Z r8 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0165
