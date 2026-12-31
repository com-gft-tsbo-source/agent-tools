---
id: T-01MB46TWREKDF6SB01YZMJZHB4
handle: T-0163
type: task
title: Limits and one Group in the loop
status: done
revision: 8
created: 2026-12-30T19:29:05.809969427Z
updated: 2026-12-31T01:00:18.816540647Z
author: agent:meta
refs:
  - id: T-01MB46TRPZD24YXAJE1BHCQC9C
    rel: depends-on
    handle: T-0162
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
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: input
    handle: TICKET-0155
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
  - name: t0155
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: t0184
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: t0202
    glob: roadmap/ticket/TICKET-0202-*.md
  - name: t0203
    glob: roadmap/ticket/TICKET-0203-*.md
  - name: t0204
    glob: roadmap/ticket/TICKET-0204-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) items 5 and 8 (input `t0197`): `max-runs` (exit 12), `max-duration` and `max-cost-usd` (exit 13) in the config under `prompt-runner.loop` and as flags over it, off by default and checked only between Runs, with the number of Runs without a reported cost in the stop event; `loop --group <key>` over `at-task next --group` ([TICKET-0184](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 10).

Tests: each limit from the config, from the flag and both; a running Run is never cut short by a limit; Runs without a cost; a Group that is finished (exit 11), needs the human (exit 10) or waits for another Group; nothing outside the Group is started.

What `--group` does with tickets and with a finished Group is in [TICKET-0203](roadmap/ticket/TICKET-0203-tickets-in-a-loop-over-one-group.md) (input `t0203`); when a limit is checked, what it measures and the fields of the `stopped` event are in [TICKET-0204](roadmap/ticket/TICKET-0204-detailing-the-limits-of-the-loop.md) (input `t0204`), on top of [TICKET-0202](roadmap/ticket/TICKET-0202-detailing-the-events-of-the-loop.md) (input `t0202`). It builds on `usecase.RunLoop` and `usecase.NextUp` of T-0162. The values and the check of the config and the flags are in C4, how the Group is given in C5. Further tests: a limit reached by the Run that finishes the work (exit 11), an approval given at a limit, a wrong value in the config and as a flag (exit 2), an unknown Group, and an agent-driven ticket a Task of the Group awaits, which is listed and not started. Update `tools/CLAUDE.md` and the row of prompt-runner in `architecture/README.md`.

## Clarifications

### C1 — 2026-12-31T00:36:46.615889456Z preflight [agent, detailing]

**Question**: What does loop --group <key> do with a roadmap ticket that a Task of the Group awaits or an open Blocker names, which next without a Group hands out to an Agent? [decision]

**Answer**: It starts no ticket. The loop stops with exit 10 and lists the ticket in waiting-for-human beside what else waits there, with its real driver (agent or human) and the reason why it concerns the Group's Task. With only claimed tickets left it stops with exit 14, as next does. Once nothing of the Group is left it stops with exit 11 and asks neither the Plan for the next Group nor the Roadmap.

**Why**: A ticket belongs to no Group, and the phase file's done-when 8 says that loop --group starts nothing outside its Group; TICKET-0197 item 8 names only at-task next --group as its source. The human then runs it with run --ticket or a loop without --group. Rejected: running the agent-driven tickets that concern the Group's Tasks, which would work on the Roadmap although one Group was asked for.

### C2 — 2026-12-31T00:36:49.510611673Z preflight [agent, detailing]

**Question**: When exactly is a limit checked, and what wins when a limit is reached and next would stop anyway? [detail]

**Answer**: Before each Run: once next has handed out a step that needs a Run, and before that Run starts. A stop of next, a Group to create, an interruption and a step repeated too often come first, so a loop whose last allowed Run finished the work ends with exit 11, not 12. An approval is no Run and is still given at a limit. max-runs counts every Run held in this call, failed ones, review Runs and ticket Runs included; max-duration is compared with how long the loop has run (totals.duration-ms), max-cost-usd with the sum of the reported costs. A limit is reached at its value (>=). When several are reached, the first in the order max-runs, max-duration, max-cost-usd gives the exit code.

**Why**: Item 5 says only 'between Runs'. The stop that tells the human more is the better one, and an approval is a formality that costs nothing. Rejected: checking right after a Run, which would report a limit although nothing is left to do.

### C3 — 2026-12-31T00:36:52.237286668Z preflight [agent, detailing]

**Question**: Which fields do the limits and --group add to the stopped event? [detail]

**Answer**: cause is the name of the limit reached, max-runs, max-duration or max-cost-usd; detail names its value and the step that was not started. totals always has runs-without-cost, the number of Runs whose run-ended has no cost-usd, Command Tasks included. With --group the data has group, the key of the Group.

**Why**: TICKET-0202 item 3 leaves the causes of the limits to this Task. runs-without-cost belongs to cost-usd, which it qualifies, so it stands beside it. The Stop Summary needs the Group to name the command that goes on.

### C4 — 2026-12-31T00:36:55.062915635Z preflight [agent, detailing]

**Question**: Which values do the limits take in the config and as flags, and how is one of the config switched off? [Task]

**Answer**: max-runs a whole number, max-duration a duration as prompt-runner.timeout takes it (seconds, or like 30s, 10m, 1h), max-cost-usd a decimal number, each above 0; anything else, and an unknown key under prompt-runner.loop, is a usage error (exit 2) before anything runs, for run too, since the section is checked as a whole. A flag replaces the value of the config, whether lower or higher; a limit of the config is lifted for one call only by a higher value.

**Why**: Follows prompt-runner.timeout and the adapters' keys. A value 0 for 'off' would be easily read as 'nothing allowed'.

### C5 — 2026-12-31T00:36:57.753870628Z preflight [agent, detailing]

**Question**: How is the Group of --group given and checked? [Task]

**Answer**: By key, Handle or Document ID, as at-task next --group takes it; at-task group show gives its key before the first step, so an unknown Group is refused at once with that command's exit code. Tickets are looked up for the Tasks of the Group only, those of an open Blocker for every Task.

**Why**: An open Blocker anywhere stops the line (ADR 0010), so its ticket matters in every Group; what other Tasks await does not concern this one.

## History

- 2026-12-30T19:29:05.759762429Z r1 agent:meta create content — created
- 2026-12-31T00:35:31.054791210Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-31T00:36:46.615889456Z agent:coder log lifecycle — decision C1 [agent, detailing]
- 2026-12-31T00:36:49.510611673Z agent:coder log lifecycle — decision C2 [agent, detailing]
- 2026-12-31T00:36:52.237286668Z agent:coder log lifecycle — decision C3 [agent, detailing]
- 2026-12-31T00:36:55.062915635Z agent:coder log lifecycle — decision C4 [agent, detailing]
- 2026-12-31T00:36:57.753870628Z agent:coder log lifecycle — decision C5 [agent, detailing]
- 2026-12-31T00:37:33.312635807Z agent:coder log lifecycle — recorded in TICKET-0203: C1; in TICKET-0204: C2, C3
- 2026-12-31T00:37:38.663491605Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-31T00:37:42.463717882Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled tickets and a finished Group under --group (TICKET-0203), when the limits are checked and their fields (TICKET-0204), and the values of the limits (C4, C5), and added them to the description and inputs.; waiting for approval
- 2026-12-31T00:37:50.429977752Z r5 agent:coder [awaiting-approval → open] approve lifecycle — approved
- 2026-12-31T00:38:01.678752799Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-31T00:43:33.422497794Z agent:coder log lifecycle — Built LoopLimits (config and flags), the check in RunLoop, --group in AtTaskQueue and NextUp, the contract; CliHarness takes a running clock for the tests of max-duration
- 2026-12-31T00:53:44.271472809Z agent:coder log lifecycle — Full mvn verify green after the last change (2472 tests, 0 failures, 1 skipped, 4:33 min); --format md and the usage error checked by hand in a scratch Workspace
- 2026-12-31T00:53:50.734684354Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-prompt-runner loop takes max-runs, max-duration and max-cost-usd from prompt-runner.loop or a flag, checked only before a Run starts, and --group <key> over at-task next --group. Beyond the outputs a reviewer should look at domain/LoopLimits, the check in usecase/RunLoop, the one-Group branch in usecase/NextUp and AtTaskQueue.waits, TICKET-0203 (no ticket is started with --group) and TICKET-0204, and the new clock() of the shared CliHarness.; waiting for review
- 2026-12-31T01:00:18.814437612Z r8 agent:reviewer [in-review → done] review submit lifecycle — approved in REVIEW-0161
