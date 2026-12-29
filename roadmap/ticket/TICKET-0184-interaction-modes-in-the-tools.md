---
id: TICKET-01MB136VH736HVNZFVGG5B98CH
handle: TICKET-0184
type: ticket
title: Interaction Modes in the Tools
status: resolved
revision: 3
created: 2026-12-29T14:28:00.170835606Z
updated: 2026-12-29T14:28:03.067469792Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: amends
    handle: TICKET-0183
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
  - id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
    rel: amends
    handle: TICKET-0169
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: amends
    handle: TICKET-0116
  - id: ADR-01MB0SZZAZZ1HZ8TYT7WT2X3CQ
    rel: derives-from
    handle: ADR-0012
kind: grilling
gist: 'Interaction Modes built in: `at-task workmode`, `task.interaction-mode`, the
  fields `interaction-mode` (kept when done) and `task-type`; without the human the
  Agent runs `approve` as a formality and a second Agent reviews with `review-task`;
  marks through `log --decided-by --session`, `session` and `decided-by` on tickets;
  `next --group`, `action: approve|review`; `at-prompt-runner next` shows the Plan''s
  next Group with exit 0 before the frontier; ADR-0012 gets a successor that leaves
  the order to the tickets.'
resolved: 2026-12-29T14:28:03.057393717Z
---
# Interaction Modes in the Tools

## Question

How are the Interaction Modes built into the Tools: the names of the command, the config key and the fields, how the marks are stored and shown, what the Agent may do in place of the human, the Prompt of the reviewing Agent, and the place, form and exit code of the next Group in `at-prompt-runner next`? Left open by the closing paragraph of [Interaction Modes](TICKET-0183-interaction-modes.md).

## Resolution

Grilled with the human on 2026-12-29 in T-0138 (Detail P6b); the rounds are in its History. Amends [Interaction Modes](TICKET-0183-interaction-modes.md) (items 1, 2 and 4), [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) (`approve`), [The order and the stops of at-prompt-runner next](TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md) item 2 (the order) and [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) item 7 (open points during the work). Built in P6b.

1. **The command**: `at-task workmode <task|group> <co-work|supported|automatic> --revision <n>`, or `--clear` in place of the mode. It takes a Task Handle, a Group Handle or a Group key. Its History line is of class `lifecycle`, so it causes no Preflight. An Agent has to give `--reason`, quoting the human's keyword (e.g. "Complete T-0140"), and is refused without it; the human needs none.
2. **Config key and fields**: `task.interaction-mode` in the config, `interaction-mode` on a Task and on a Group. `show`, `list` and the Group views add the derived `interaction: {mode, source}`, `source` being `task`, `group` or `config`.
3. **Special Tasks**: the field `task-type` with `group-detail`, `group-review`, `group-close` or `roadmap`, set with `create` or `update`, absent on an ordinary Task. No Document Type of its own (rejected: the same fields and lifecycle as any Task, while refs, code and `type = task` filters would have to know the new type). `lint` warns when a Group has two Tasks with the same `group-…` value.
4. **When a mode takes effect**: `start` records the mode of the Run in the Task, and the Run's `finish` follows it. The review counts as the next Run and follows the mode that applies when the Review Report is submitted. The approval is a step of its own and follows the mode that applies when it is given (item 6).
5. **The field is kept**: it is not removed when the Task or Group is done. It has no effect on what is finished; a `redo`, or a Task added to the Group later, works in the kept mode until it is changed or cleared. This replaces "lasts until that is done" in item 2 of [Interaction Modes](TICKET-0183-interaction-modes.md).
6. **The Agent's approval**: `finish` of a Preflight that changed the Task ends in `awaiting-approval` in every mode. Where the mode means without the human, the Agent that ran the Preflight runs `at-task approve` itself, and the History names it; `at-task` refuses an Agent's `approve` in any other case, as before. This approval is a formality: the Agent checks nothing again and no second Agent takes part. It also covers a Task that already awaited approval when the mode changed.
7. **The Agent's review**: without the human, a stored `human` or `agent+human` counts as `agent`; `none` stays `none`; the stored value does not change. A second Agent with a fresh context writes the Review Report and submits it: an approving verdict moves the Task to `done`, `changes-requested` is rework. `at-task` cannot tell whether the context was fresh; the Prompts and `CLAUDE.md` require it.
8. **Marks on a Task**: `at-task log` takes `--decided-by user|agent` and `--session grilling|detailing`, only together, one call per decision. The Tool writes a fixed prefix into the History line, e.g. `decision [user, grilling]: …`. `show` lists them as `decisions`, `progress` counts them per mark. No new section in the Task file.
9. **Marks on tickets**: a Detail ticket has the field `session: grilling|detailing`, set by `ticket resolve --session`; each numbered item of its Resolution ends in `[user]` or `[agent]`, and `lint` warns when a ticket that has the field has an item without a mark. The Agent's own decision ticket has the field `decided-by: agent`, set by `ticket resolve --decided-by agent`; `at-roadmap show` marks it "(decided by the Agent)" in Decisions so far, and `list --filter` finds it.
10. **`at-task next --group <key>`**: today's exit codes, read for that Group: 11 when nothing of it is left, 10 when it needs the human, 14 when one of its Tasks is running. An open Blocker anywhere still stops the line ([ADR 0010](../../docs/adr/ADR-0010-a-single-open-blocker-stops-all-processi.md)). A Group that waits for a Task outside it exits 10 and names that Task.
11. **Agent steps in `next`**: a Task in `awaiting-approval` or `in-review` whose step an Agent may do is handed out with exit 0 and `action: approve` or `action: review`, before a new Ready Task. `--claim` starts nothing for it. `at-prompt-runner next` passes the field on. With the human, everything stays as it was.
12. **The next Group in `at-prompt-runner next`**: once the Task List is empty, before the rest of the Map's frontier and the Map. It is the first `### <key>: <title>` under `## Groups` of the approved Transformation Plan whose key is not in the Task List; without an approved Plan the step is skipped. The entry is `{kind: group, handle: <key>, title, driver: agent, reason, plan: PLAN-NNNN}` with exit 0, since the human approved the Plan and creating the Group decides nothing new (exit 10 was the alternative).
13. **The ADR**: [ADR 0012](../../docs/adr/ADR-0012-deciding-is-kept-apart-from-implementing.md) gets a successor that keeps the principle (one order over both stores, only shown, stopping at human-driven tickets) and leaves the exact order to the tickets, so that the next change of the order needs no new ADR. The Task that builds item 12 drafts it, the human approves it.
14. **The reviewing Agent's Prompt**: a generic template `review-task`, which `at-template render --task` picks for an `in-review` Task an Agent may review. It carries the Task's Prompt, the finish summary and the outputs. The reviewer checks the outputs and the diff against the description and the inputs, runs the tests, changes nothing in the work, writes a Review Report with `at-doc` and submits it with `at-task review submit`. `reviewer/review-document` (P9) and `reviewer/review-code` (P10) may replace it.
15. **Open points during the work**: without the human, the Execute Run decides what the inputs leave open within the limits of item 5 of [Interaction Modes](TICKET-0183-interaction-modes.md), each decision recorded as in item 8 with `agent` and `detailing`. What goes beyond them, or is in doubt, is a ticket and a Blocker as before. With the human nothing changes.
16. **Headless Runs**: P6b covers sessions only. The loop of P7 needs a review Run for a Task without the human; the closing of P6b writes that into P7's phase file. The Prompts of a headless Run stay with P9.

## History

- 2026-12-29T14:28:00.105785036Z r1 agent:meta ticket create content — created
- 2026-12-29T14:28:01.499872154Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-29T14:28:03.060580926Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
