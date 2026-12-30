---
id: T-01M9TAPJBH5R8CWJBTDPWTHCF1
handle: T-0136
type: task
title: Detail P7
status: done
revision: 11
created: 2026-12-14T13:08:32.260493500Z
updated: 2026-12-30T19:32:50.758127709Z
author: agent:meta
refs:
  - id: T-01M9TAPBBQMZTD3VMY6QWNWQT2
    rel: depends-on
    handle: T-0135
  - id: T-01M9TANXTVGQ7VJWBFNJA731B3
    rel: depends-on
    handle: T-0133
  - id: T-01MB11W1Q6AQYWS752QG0P7FTZ
    rel: depends-on
    handle: T-0138
  - id: T-01MB139ZSCECG87XJCR7PRGFQ0
    rel: depends-on
    handle: T-0149
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: input
    handle: TICKET-0116
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: input
    handle: MAP-0001
    via:
      - glob
    pins:
      preflight:
        revision: 8
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: input
    handle: TICKET-0183
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: input
    handle: TICKET-0185
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
group: p7
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: next-phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: map
    glob: roadmap/map/MAP-0001-*.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: detail-p6b
    glob: roadmap/ticket/TICKET-0185-*.md
outputs:
  - path: architecture/roadmap/phase-7-orchestration-tools.md
rework: 0
attempts: 0
blockers: []
task-type: group-detail
preflight-validation:
  revision: 7
  policy: v2
---
Derive the Tasks of this Group, `p7`, as its first Task ([Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) items 8 and 13, input `modes`, amending [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 1, input `uninterrupted`): create them and complete the Group's description from the phase file of P7 (input `next-phase`) and the tickets it links, with Deliverables and a 'done when' list in the phase file, and record the Detailing as the Detail step of `CLAUDE.md` says (one Detail ticket naming every new Task, one decision ticket where a decision changes). It builds on [Detailing P6](roadmap/ticket/TICKET-0156-detailing-p6.md) (input `detailing`), on [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detail-p6b`) and on the charting of Impact handling on the Map (input `map`): where that charting put Impact handling work into or before P7, the session takes it in. The session settles the Map's fog on the Orchestrator and Parallel Mode and every open ticket the phase file gives to P7: each is decided, an `awaits` of the one P7 Task it affects, or given to a later phase; open tickets are never named by input glob. The Tasks are derived in one grilling session with the human, as Detail P6 (T-0110) was: call the Skill tool with `agent-tools-core:grilling`, right after this Task's Preflight, recording each decision as soon as it is settled as a Clarification, one `at-task log T-0136 --decided-by <user|agent> --session grilling --question … --message …` per decision ([Clarifications in the Task file](roadmap/ticket/TICKET-0192-clarifications-in-the-task-file.md), [Clarifications in a grilling session](roadmap/ticket/TICKET-0193-clarifications-in-a-grilling-session.md)); the Detail ticket is resolved with `--session grilling`, each item of its Resolution ending in its mark. The last Tasks of `p7` are its review and its closing; no Task details P8. The new Tasks and tickets have no Handles yet: the finish summary names them.

## Clarifications

### C1 — 2026-12-30T19:19:39.619853562Z execute [agent, grilling]

**Question**: What starts the loop? [decision]

**Answer**: at-prompt-runner loop: repeats 'ask next, do one step' in one process until something stops it, reusing the code behind run. The Tool drives the loop; in P11 the Orchestrator Agent is called only for judgement calls.

### C2 — 2026-12-30T19:19:42.670548973Z execute [agent, grilling]

**Question**: What does an iteration do with each item next returns? [decision]

**Answer**: A Ready Task: a Run as run --task does; when the Task changed in between, next is asked again. action approve: the loop calls at-task approve itself, without an Agent. action review: a review Run. An agent-driven ticket: a Run as run --ticket does. A Group to create: stop with exit 10.

**Why**: The approval is a formality; the description of a Group's Detail Task needs a Prompt, which P9 brings.

### C3 — 2026-12-30T19:19:45.543962255Z execute [agent, grilling]

**Question**: How does an Agent's review run headless? [decision]

**Answer**: run --task accepts an in-review Task whose review an Agent may do and starts a fresh session with the Prompt review-task. at-task records the Run and a Lease while the status stays in-review. review submit or blocker add ends the Run; an end without either is a Failed Run and counts an attempt, above the limit a Blocker. The Run record gets the stage review.

**Why**: Two reviewers never take the same Task.

### C4 — 2026-12-30T19:19:48.493439365Z execute [agent, grilling]

**Question**: What does the loop do after failed and aborted Runs? [decision]

**Answer**: After a failed Run it goes on, since at-task counts attempts and raises the Blocker. An aborted Run stops it: exit 13 at the usage or credit limit, 130 on Ctrl-C, otherwise exit 10 with the reason. It does not wait for a limit to reset. The diagnosis of a Blocker stays with P11.

**Why**: An aborted Run costs no attempt, so a missing AI CLI would make the loop spin forever.

### C5 — 2026-12-30T19:19:51.314536967Z execute [agent, grilling]

**Question**: Which limits does the loop enforce? [decision]

**Answer**: Three optional ones, in the config under prompt-runner.loop or by flag, off by default and checked only between Runs: max-runs (exit 12), max-duration and max-cost-usd (exit 13). Runs that report no cost count as 0, and the stop event says how many there were.

### C6 — 2026-12-30T19:19:54.255640242Z execute [agent, grilling]

**Question**: What is the shape of the stop event? [decision]

**Answer**: One event per line: run-started, run-ended, approved, and last stopped. stopped holds the reason, what next reported (such as waiting-for-human), each Run with its item and outcome, and the totals for time, tokens and cost.

### C7 — 2026-12-30T19:19:57.123090848Z execute [agent, grilling]

**Question**: What does P7 deliver of the Stop Summary? [decision]

**Answer**: A version without AI: a built-in template turns the stop event into Markdown (done, blocked and why, what the human has to do, with the commands), written to runs/stop-summary.md, replaced at each stop, no Document. P11 may put an Agent's text in its place.

### C8 — 2026-12-30T19:20:00.021126671Z execute [agent, grilling]

**Question**: Does the loop take over the Group keywords? [decision]

**Answer**: No. The loop gets --group <key>, which uses at-task next --group; the keywords stay in the session for now.

**Why**: The headless Prompts come in P9, and the commit per Task is a rule of this repository, not of the product.

### C9 — 2026-12-30T19:20:02.952779833Z execute [agent, grilling]

**Question**: How is Parallel Mode granted, and for how long? [decision]

**Answer**: With loop --parallel <n>, for that one call, and with --group for that Group only. An Agent as author is refused. There is no config key.

**Why**: It is never on by accident.

### C10 — 2026-12-30T19:20:05.882743602Z execute [agent, grilling]

**Question**: TICKET-0175: do research and errand tickets become Tasks? [decision]

**Answer**: No, the model stays as it is: prototype is not split, no ticket waits on a Task, and an errand with driver human covers human work.

**Why**: run --ticket already runs these tickets headless; a change would buy little and cost a migration and a cycle check across both stores.

### C11 — 2026-12-30T19:20:08.886406582Z execute [agent, grilling]

**Question**: TICKET-0176: what happens when an input changes during its Task's Preflight or Execute Run? [decision]

**Answer**: start records the revisions of all inputs and the matches of the input globs. A Preflight's finish pins those instead of the current ones; it still succeeds when something changed, and the next start finds the Pin stale and runs a new Preflight. An Execute Run's finish names the inputs changed since start in the History, without automatic rework. Knowingly left open: the moment between rendering the Prompt and start.

### C12 — 2026-12-30T19:20:11.828891612Z execute [agent, grilling]

**Question**: TICKET-0161: does a new glob match created by the Task's own Run make its Pin stale? [decision]

**Answer**: No: it joins the Pin at finish when its first History line carries one of the Task's own Runs. A vanished match always makes the Pin stale.

**Why**: Nothing proves who caused a vanished match.

### C13 — 2026-12-30T19:20:14.990728525Z execute [agent, grilling]

**Question**: TICKET-0181: do the commands of Sets and Loops get a Run record? [decision]

**Answer**: No, the History is enough. A Loop records its filter command and how many items it kept and skipped. generator, output-hash, changed-files and the outdated warnings example leave the Run schema, and VISION is corrected.

**Why**: A Set already records command, exit code and output hash in its History.

### C14 — 2026-12-30T19:20:17.871452940Z execute [agent, grilling]

**Question**: TICKET-0196: how does the human get to their own report after an Agent's approval? [decision]

**Answer**: A Review Report already linked to its Task by review submit no longer counts as open, so the human's at-review create works at once.

### C15 — 2026-12-30T19:20:20.929919600Z execute [agent, grilling]

**Question**: TICKET-0158: what does the launcher do without a writable TMPDIR? [decision]

**Answer**: It tries mktemp, then $TEMP, $HOME and the installation's directory; only if all fail does it refuse, with a message that names the fix. It never falls back to the command line.

**Why**: The command line would silently damage text.

### C16 — 2026-12-30T19:20:23.898489749Z execute [agent, grilling]

**Question**: TICKET-0157: how does launcher.cmd keep non-ASCII arguments intact? [decision]

**Answer**: It hands over to the sh launcher when it finds Git Bash, by the search the exec adapter uses. Without Git Bash it runs as today, and the limitation is documented. Its Task needs one check by the human on Windows.

### C17 — 2026-12-30T19:20:27.011541401Z execute [agent, grilling]

**Question**: TICKET-0162: how does LauncherArgumentsTest pass under LC_ALL=C? [Task]

**Answer**: The test is fixed, not the launcher: it passes the text through a UTF-8 script file, so the build's locale no longer matters.

### C18 — 2026-12-30T19:25:41.429395567Z execute [agent, grilling]

**Question**: What runs at the same time in Parallel Mode? [decision]

**Answer**: Up to n Runs of Tasks: Preflight, Execute, Quality check and review. Whenever one ends, the loop asks again and fills the free place. A ticket runs alone, once no Task is running.

### C19 — 2026-12-30T19:25:44.585467136Z execute [agent, grilling]

**Question**: What does at-task ready do with an Agent's approvals and reviews? [decision]

**Answer**: It returns them with action approve or review, before the Ready Tasks, as next does, and gets --group <key>.

### C20 — 2026-12-30T19:25:47.484735170Z execute [agent, grilling]

**Question**: What happens to active Runs when something stops the loop (a Blocker, an aborted Run, a limit)? [decision]

**Answer**: The loop starts nothing new, lets the active Runs finish, then stops and reports them all. Only Ctrl-C ends the active Runs.

### C21 — 2026-12-30T19:25:50.441409129Z execute [agent, grilling]

**Question**: How does Parallel Mode deal with the one working tree all Agents share? [decision]

**Answer**: An Execute Run of a Task without declared outputs runs alone, and a Task under review counts as running, so nobody changes its outputs meanwhile. The remaining risk is the human's when granting it, and the help text says so.

**Why**: The overlap check sees declared outputs only; separate copies per Agent would need git, which the product never uses.

### C22 — 2026-12-30T19:25:53.367609724Z execute [agent, grilling]

**Question**: Which Tasks does p7 have, in which order? [detail]

**Answer**: 1 the human's report after an Agent's approval (0196); 2 the launchers (0157, 0158, 0162); 3 inputs recorded at start (0176, 0161); 4 commands of Sets and Loops in the History, Run schema cleaned up (0181); 5 the claim of a review in at-task; 6 the review Run in run --task; 7 at-prompt-runner loop: steps, stops, events; 8 the loop's limits and --group; 9 the Stop Summary; 10 at-task ready with approvals, reviews and --group; 11 loop --parallel; 12 P7 review; 13 Close P7.

### C23 — 2026-12-30T19:25:56.226228718Z execute [agent, grilling]

**Question**: Which Task is the first use without the human? [detail]

**Answer**: Task 1, worked with 'Complete T-NNNN' before any Group keyword; the human then reads its Clarifications and Review Report. The human's Windows check of the launchers moves to the P7 review, so that Task 2 does not stop for it.

**Why**: It is small, self-contained and easy to check.

### C24 — 2026-12-30T19:25:59.133012518Z execute [agent, grilling]

**Question**: Which dependencies, roles and reviews do the Tasks have? [detail]

**Answer**: One chain, Task 1 depending on T-0136. coder for 1 to 11, reviewer for 12, meta for 13; all review: human, which the Interaction Mode overrides; 12 and 13 labelled no-code with task-type group-review and group-close.

### C25 — 2026-12-30T19:26:02.076999962Z execute [agent, grilling]

**Question**: Which working rules does the Group have? [detail]

**Answer**: Those of p6b without its ban on the new modes. at-prompt-runner starts no real Agent, tests use the stub adapter, and the loop never runs on this repository's own Workspace in P7.

### C26 — 2026-12-30T19:26:05.089502828Z execute [agent, grilling]

**Question**: Where do the decisions go? [detail]

**Answer**: 0157, 0158, 0161, 0162, 0175, 0176, 0181 and 0196 are resolved with their own answers; one new decision ticket 'The loop of at-prompt-runner' amends 0013, 0155 and 0184; one Detail ticket 'Detailing P7' names every Task. Each Task has as inputs the phase file, the Detail ticket and the tickets it builds.

### C27 — 2026-12-30T19:26:08.115040732Z execute [agent, grilling]

**Question**: What changes on the Map and in other files? [detail]

**Answer**: The fog on the Orchestrator and Parallel Mode leaves the Map; 'Impact orchestration' and P8b no longer wait for 0175; P9 notes that the loop stops at a Group to create until its Prompt exists; CONTEXT.md gets 'review Run' and a sharper Parallel Mode, VISION its P7 row.

### C28 — 2026-12-30T19:26:11.168350272Z execute [agent, grilling]

**Question**: When is P7 done? [detail]

**Answer**: One item per Task 1 to 11, plus: with the stub adapter, loop works a scratch Workspace from Preflight through review to exit 11, alone and with --parallel 2; a 'Complete' Task was read by the human; the launchers are checked on Windows; mvn verify is green and the docs match.

## History

- 2026-12-14T13:08:32.211869300Z r1 agent:meta create content — created
- 2026-12-29T14:04:44.299284850Z r2 agent:wayfinder update content {description, group, depends-on, inputs} — updated
- 2026-12-29T14:29:50.500836488Z r3 agent:meta update content {depends-on} — updated
- 2026-12-30T09:58:33.437676455Z r4 agent:meta update content {task-type} — updated
- 2026-12-30T19:04:13.679604966Z r5 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-30T19:05:05.565750063Z r6 agent:meta refine content {description, inputs} — refined
- 2026-12-30T19:05:07.908295388Z agent:meta log lifecycle — Preflight: added TICKET-0185, the Detail ticket naming T-0136, as input detail-p6b; the description now records decisions as Clarifications (TICKET-0192, TICKET-0193) and resolves the Detail ticket with its marks (TICKET-0189)
- 2026-12-30T19:05:10.702867885Z agent:meta log lifecycle — Preflight: nothing else found; checked the description against its inputs, TICKET-0184, 0169, 0117, 0013, 0155, the P6b review, PLAN-0005, the Detail Tasks before it (T-0110, T-0138) and the 18 open tickets: 0157, 0158, 0161, 0162, 0175, 0176, 0181 and 0196 are P7's and settled in the session, the other ten belong to later phases
- 2026-12-30T19:05:15.145014743Z r7 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight added TICKET-0185 as input detail-p6b and brought the recording of decisions in the description up to TICKET-0192 and 0193; no question was open.; waiting for approval
- 2026-12-30T19:11:09.163447669Z r8 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T19:11:22.718983318Z r9 agent:meta [open → in-progress] start lifecycle — started
- 2026-12-30T19:19:39.619853562Z agent:meta log lifecycle — decision C1 [agent, grilling]
- 2026-12-30T19:19:42.670548973Z agent:meta log lifecycle — decision C2 [agent, grilling]
- 2026-12-30T19:19:45.543962255Z agent:meta log lifecycle — decision C3 [agent, grilling]
- 2026-12-30T19:19:48.493439365Z agent:meta log lifecycle — decision C4 [agent, grilling]
- 2026-12-30T19:19:51.314536967Z agent:meta log lifecycle — decision C5 [agent, grilling]
- 2026-12-30T19:19:54.255640242Z agent:meta log lifecycle — decision C6 [agent, grilling]
- 2026-12-30T19:19:57.123090848Z agent:meta log lifecycle — decision C7 [agent, grilling]
- 2026-12-30T19:20:00.021126671Z agent:meta log lifecycle — decision C8 [agent, grilling]
- 2026-12-30T19:20:02.952779833Z agent:meta log lifecycle — decision C9 [agent, grilling]
- 2026-12-30T19:20:05.882743602Z agent:meta log lifecycle — decision C10 [agent, grilling]
- 2026-12-30T19:20:08.886406582Z agent:meta log lifecycle — decision C11 [agent, grilling]
- 2026-12-30T19:20:11.828891612Z agent:meta log lifecycle — decision C12 [agent, grilling]
- 2026-12-30T19:20:14.990728525Z agent:meta log lifecycle — decision C13 [agent, grilling]
- 2026-12-30T19:20:17.871452940Z agent:meta log lifecycle — decision C14 [agent, grilling]
- 2026-12-30T19:20:20.929919600Z agent:meta log lifecycle — decision C15 [agent, grilling]
- 2026-12-30T19:20:23.898489749Z agent:meta log lifecycle — decision C16 [agent, grilling]
- 2026-12-30T19:20:27.011541401Z agent:meta log lifecycle — decision C17 [agent, grilling]
- 2026-12-30T19:25:41.429395567Z agent:meta log lifecycle — decision C18 [agent, grilling]
- 2026-12-30T19:25:44.585467136Z agent:meta log lifecycle — decision C19 [agent, grilling]
- 2026-12-30T19:25:47.484735170Z agent:meta log lifecycle — decision C20 [agent, grilling]
- 2026-12-30T19:25:50.441409129Z agent:meta log lifecycle — decision C21 [agent, grilling]
- 2026-12-30T19:25:53.367609724Z agent:meta log lifecycle — decision C22 [agent, grilling]
- 2026-12-30T19:25:56.226228718Z agent:meta log lifecycle — decision C23 [agent, grilling]
- 2026-12-30T19:25:59.133012518Z agent:meta log lifecycle — decision C24 [agent, grilling]
- 2026-12-30T19:26:02.076999962Z agent:meta log lifecycle — decision C25 [agent, grilling]
- 2026-12-30T19:26:05.089502828Z agent:meta log lifecycle — decision C26 [agent, grilling]
- 2026-12-30T19:26:08.115040732Z agent:meta log lifecycle — decision C27 [agent, grilling]
- 2026-12-30T19:26:11.168350272Z agent:meta log lifecycle — decision C28 [agent, grilling]
- 2026-12-30T19:30:33.931799527Z agent:meta log lifecycle — recorded in TICKET-0197 (decision, amends TICKET-0013, 0155, 0184): C1 to C9, C18 to C21; in TICKET-0175: C10; 0176: C11; 0161: C12; 0181: C13; 0196: C14; 0158: C15; 0157: C16; 0162: C17; in TICKET-0198 (Detailing P7): C22 to C28
- 2026-12-30T19:30:37.040602834Z agent:meta log lifecycle — Recorded: T-0156 to T-0168 in p7, the Group's rules, MAP-0001 without the fog on the Orchestrator and Parallel Mode, the phase file, P8b, P9, VISION's P7 row, CONTEXT.md (Review Run, Parallel Mode, Stop Summary); at-task, at-roadmap and at-doc lint clean; parked: none
- 2026-12-30T19:30:41.279384016Z r10 agent:meta [in-progress → in-review] finish lifecycle — finished: Detailed P7: Tasks T-0156 to T-0168 in Group p7, decision ticket TICKET-0197 (the loop of at-prompt-runner, amends 0013, 0155, 0184), Detail ticket TICKET-0198, the open tickets TICKET-0157, 0158, 0161, 0162, 0175, 0176, 0181 and 0196 resolved, the phase file with Deliverables and Done when, the Group's rules; beyond the outputs look at MAP-0001's Not yet specified, CONTEXT.md (Review Run, Parallel Mode, Stop Summary), VISION's P7 row, P8b and P9, and at what is left to Preflights: the command that claims a review (T-0160) and how ready marks a Task without outputs (T-0165).; waiting for review
- 2026-12-30T19:32:50.757646224Z r11 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0153
