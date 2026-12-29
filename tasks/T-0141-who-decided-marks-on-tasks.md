---
id: T-01MB138ZAFKRFVN83NW08BSSNR
handle: T-0141
type: task
title: 'Who decided: marks on Tasks'
status: done
revision: 8
created: 2026-12-29T14:29:09.587553995Z
updated: 2026-12-29T17:05:35.326688173Z
author: agent:meta
refs:
  - id: T-01MB138VJJM3GF9B71PAQGD401
    rel: depends-on
    handle: T-0140
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: input
    handle: TICKET-0183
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
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: input
    handle: TICKET-0185
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: input
    handle: TICKET-0007
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: model
    glob: roadmap/ticket/TICKET-0007-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Record each decision of a Task with who made it and in which kind of session (`decision` item 8). The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do.

- `at-task log` takes `--decided-by user|agent` and `--session grilling|detailing`. Usage errors (exit 2): one without the other, `user` with `detailing` (a session without the human), and a decision with a blank message.
- The Tool writes the fixed prefix, e.g. `decision [user, grilling]: `, into the History line; the line stays `lifecycle`. A plain `log` whose message starts with a complete valid prefix is refused (exit 2, naming the two flags), since its line could not be told from a decision; `decision: …` or `decision [foo]: …` stays an ordinary entry.
- `show` lists the decisions as `decisions`, oldest first, over the whole History (also from before a `redo`): `{decided-by, session, text, instant}`, `text` without the prefix; left out when there are none.
- `progress` counts them per mark over the whole Task List: `decisions: {user: n, agent: n}`, both keys always there; no counts per Group. Both also with `--format md`.
- The Prompt data carries them as `.task.decisions` in the same shape, an empty list when there are none, for T-0145, which lists them in the Prompt; no Prompt Template changes here.
- `CONTEXT.md` gets the term **Decision Mark**: who made a recorded decision (`user` when the human chose something other than the proposal, else `agent`) together with the kind of session (`grilling` or `detailing`); separate from the Decisions of a Dialogue, which carry no mark and are not counted.

Builds on the Task model (input `model`) and the History in `common`. Outside its scope: marks on tickets (T-0142), the Prompts (T-0145). Tests: `CliHarness` tests for the prefix, the refusals, `show` (also after a `redo`), `progress`, both with `--format md`, and the Prompt data. Help texts, README's `task` row and `CONTEXT.md` follow.

## History

- 2026-12-29T14:29:09.536712330Z r1 agent:meta create content — created
- 2026-12-29T16:43:01.904663750Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T16:45:14.078184065Z r3 agent:coder refine content {description} — refined
- 2026-12-29T16:45:16.684921540Z agent:coder log lifecycle — Preflight Q1 (the human accepted the proposal): a plain log starting with a complete valid prefix is refused, exit 2
- 2026-12-29T16:45:19.910562535Z agent:coder log lifecycle — Preflight Q2 (accepted): user with detailing and a decision with a blank message are refused, exit 2
- 2026-12-29T16:45:23.035313949Z agent:coder log lifecycle — Preflight Q3 (accepted): show lists decisions as {decided-by, session, text, instant}, oldest first over the whole History, left out when none
- 2026-12-29T16:45:26.161348160Z agent:coder log lifecycle — Preflight Q4 (accepted): progress has decisions {user, agent} over the whole Task List, both keys always, no counts per Group
- 2026-12-29T16:45:29.253348095Z agent:coder log lifecycle — Preflight Q5 (accepted): the Prompt data carries .task.decisions, empty when none; the templates stay with T-0145
- 2026-12-29T16:45:32.342306763Z agent:coder log lifecycle — Preflight Q6 (accepted): the term in CONTEXT.md is Decision Mark
- 2026-12-29T16:45:37.309979902Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Six points left open settled with the human: the refusals of log, the shape of decisions in show, progress and the Prompt data, and the term Decision Mark; waiting for approval
- 2026-12-29T16:45:57.395008722Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T16:46:11.836320723Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T16:48:04.876807333Z agent:coder log lifecycle — Wrote the tests (red), then log --decided-by --session, decisions in show, progress and the Prompt data, help texts, README, CONTEXT.md
- 2026-12-29T17:04:37.049406474Z agent:coder log lifecycle — mvn verify green (baseline on main too); show, progress, the refusal and the help checked with the built launcher
- 2026-12-29T17:04:41.957322183Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: log --decided-by --session records a decision with its Decision Mark; show, progress and the Prompt data give the decisions. Look also at domain/Decision.java (the only place that knows the prefix), at its rule that a plain log with the prefix is refused, and at tools/CLAUDE.md; waiting for review
- 2026-12-29T17:05:35.326152877Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0138
