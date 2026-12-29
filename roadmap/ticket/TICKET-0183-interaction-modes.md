---
id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
handle: TICKET-0183
type: ticket
title: Interaction Modes
status: resolved
revision: 3
created: 2026-12-29T14:03:57.573950987Z
updated: 2026-12-29T14:04:00.072038158Z
author: agent:wayfinder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY90PR6M1WQ8YJG82YP
    rel: amends
    handle: TICKET-0032
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: amends
    handle: TICKET-0033
  - id: TICKET-01M8EGSPYGYR7CQT38WEVJJ6WQ
    rel: amends
    handle: TICKET-0070
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: amends
    handle: TICKET-0080
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: amends
    handle: TICKET-0116
  - id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
    rel: amends
    handle: TICKET-0117
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
  - id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
    rel: amends
    handle: TICKET-0169
kind: grilling
gist: how much the work on Tasks and Groups involves the human is an Interaction Mode,
  `co-work` (as before), `supported` (detailing, review and closing of a Group with
  the human) or `automatic`; a config default, changed for a Group or Task by command
  or keyword ('Work on' / 'Complete' a Task or group); without the human the skill
  `detailing` accepts its own proposals, a second Agent reviews, and only a changed
  decision, an ADR, the Whitelist or later phases stop; each decision is marked `user`
  or `agent`; a Group starts with its own Detail Task, and `at-prompt-runner next`
  shows the next Group to create. Built in P6b, before P7.
resolved: 2026-12-29T14:04:00.062400918Z
---
# Interaction Modes

## Question

Working a Task asks the human up to three times: the Preflight's grilling, the approval after it and the review. The human finds most proposals on implementation details acceptable (at most 2 of about 130 Review Reports asked for changes) and wants to work the Task List with less interaction, while the Roadmap and Blockers stay as they are. How does the human choose how much the work on Tasks and Groups involves them, who decides what when they are not asked, and how can they tell afterwards which decisions were theirs?

## Resolution

Grilled with the human on 2026-12-29; the rounds are in the Map's History. New term: Interaction Mode; Detailing changed. No ADR of its own; the change of `next` (item 11) touches the order in [ADR 0012](../../docs/adr/ADR-0012-deciding-is-kept-apart-from-implementing.md). Built in P6b ([phase-6b-interaction-modes.md](../../architecture/roadmap/phase-6b-interaction-modes.md)), before P7; until then everything works as before.

Amends [Task model](TICKET-0007-task-model.md) (who reviews), [Complete Task Prompts](TICKET-0032-complete-task-prompts.md) (what "Work on T-NNNN" means), [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) (`approve`), [Reviewing a phase](TICKET-0070-reviewing-a-phase.md) (who decides the findings), [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) (the Preflight's questions), [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) items 1, 3 and 9, [One next across Tasks and tickets](TICKET-0117-one-next-across-tasks-and-tickets.md) items 3 and 4, [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 10 and [The order and the stops of at-prompt-runner next](TICKET-0169-the-order-and-the-stops-of-at-prompt-run.md) item 2.

1. **Three Interaction Modes** for the work on Tasks and Groups:
   - `co-work`: today's way. The Preflight grills the human, the human approves and reviews.
   - `supported`: the Tasks that detail, review and close a Group work as in `co-work`, all others as in `automatic`.
   - `automatic`: no interaction. The Preflight settles its questions with the skill `detailing` (item 6), the Agent approves the changed Task, a second Agent with a fresh context reviews the result. Changes it requests are rework; above the rework limit they become a Blocker.

   Blockers work as before in every mode, and so does all work on the Roadmap, apart from item 5.
2. **Where it is set**: a default for the whole Workspace in its config, `co-work` when absent, and a temporary change on a Group or a Task. The Task comes before its Group, the Group before the config. The change is stored on the Task or Group, lasts until that is done, and is replaced by the next one; it can be made on a Group already started. It applies from the next Run on and causes no new Preflight.
3. **Setting it**: one `at-task` command sets or clears the mode of a Group or Task at any time before it is done, also ahead of time, on a Draft or on a Group that holds only its Detail Task. Every mode is allowed on a Task; on an ordinary one `supported` means the same as `automatic`. The choice is the human's: they run the command, or an Agent runs it on the human's keyword (item 4), which the History records. No Prompt offers it to an Agent. `show`, `list` and the Group views display the mode that applies and where it comes from (Task, Group, config).
4. **The keywords**:
   - "Work on T-NNNN": `co-work` for that Task.
   - "Complete T-NNNN": `automatic` for that Task, all its Stages.
   - "Work on group `<key>`": `supported` for the Group.
   - "Complete group `<key>`": `automatic` for the Group.
   - "Detail T-NNNN" keeps its meaning, the Preflight ahead of time.

   The config default covers what starts without a keyword, such as a headless Run. While a mode applies, it overrides `review: human` and `approve: human` without changing the stored values; `review: none` stays `none`.
5. **What the Agent decides without the human**: points at the levels Task and detail, and a point at the level decision when the existing decisions only leave it open and it concerns the current Group alone. The latter goes into a decision ticket marked as the Agent's, which `at-roadmap show` lists as such. It stops for the human, with an open ticket and a Blocker, when a point changes or contradicts an existing decision, touches an ADR or the Whitelist, or reaches into later phases; when in doubt, it stops. (Stopping at every decision was rejected: the Preflights of 8 of the 12 build Tasks of P6 led to a decision ticket now resolved.)
6. **The skill `detailing`**: a thin skill in `agent-tools-core` that takes its method from `grilling` (design tree, rounds, levels) and states only the differences: it answers each question with its own recommendation within item 5 and records question, answer and a one-line reason. It refuses a ticket or a Map as its subject.
7. **Who decided**: each decision recorded in a Task or a Detail ticket carries a mark, `user` when the human chose something other than the proposal, else `agent`. The record also names the kind of session, `grilling` or `detailing`, which tells a proposal the human accepted from one nobody looked at. Decision tickets carry no mark, except the ones of item 5.
8. **The life of a Group**: a Group starts with the Task that details it and ends with its review and its closing. A Task field names these special Tasks: `group-detail`, `group-review`, `group-close`, and `roadmap` for a Task that is itself a session on the Map; an ordinary Task has none. The last Task of a Group is its closing, no longer the detailing of the next one.
9. **Special Tasks and the mode**:
   - A `roadmap` Task is always `co-work`; only its dependants wait.
   - A `group-detail` Task under `automatic` derives the Tasks within item 5. Open tickets of the Map that the Group has to settle stay the human's: they go into one Blocker before any Task is created.
   - A `group-review` and a `group-close` under `automatic`: the Agent accepts the proposed outcome of each finding (fix, defer, accept), marked `agent`. Steps only the human may take, such as approving an ADR or a Transformation Plan, go into one Blocker at the end of the closing.
   - A mode set on a Group never applies to a Task that details another Group; the config or a keyword for that Task does. A Group keyword finishes the rest and stops before it.
10. **What a Group keyword runs**: the Group's Tasks one after another in the same session, until the Group is done or something needs the human. A Task without the human runs in a subagent with a fresh context, its review in another; a Task with the human runs in the main session. `at-task next` can be limited to a Group for this. The loop of P7 may take it over.
11. **The next Group**: no Task creates it. `at-prompt-runner next` shows it as the next action: create the next Group of the Transformation Plan with its `group-detail` Task. It has to come before the rest of the Map's frontier, or open tickets of later phases would hide it. The exact place in the order, its form and exit code are settled in Detail P6b, together with the successor of ADR 0012 if the order it states changes.
12. **Branches**: a Group keyword uses one branch with one commit per Task and one PR at the end, which the human merges; a single Task keeps its own PR. This is a rule of this repository's `CLAUDE.md`, since the product never uses git.
13. **The switch-over**: P6b is inserted between P6 and P7, nothing renumbered. The Groups `p6b` and `p7` are created now, each with its Detail Task; T-0136 (Detail P7) moves from `p6` to `p7` and waits for the closing of `p6b`. `p6b` itself is worked in today's way. Its closing asks the human to supersede the Transformation Plan for the new Group.

Left to Detail P6b: the names of the command, the config key and the fields; how the marks are stored and shown; the changes to the Preflight and Task Prompts and to `CLAUDE.md`; the Prompt of the reviewing Agent; the order of the Tasks. The Prompts of a headless Run stay with [The Task Prompts in a headless Run](TICKET-0166-the-task-prompts-in-a-headless-run.md) (P9).

## History

- 2026-12-29T14:03:57.520253159Z r1 agent:wayfinder ticket create content — created
- 2026-12-29T14:03:58.839725064Z r2 agent:wayfinder [open → claimed] claim lifecycle — claimed
- 2026-12-29T14:04:00.065154193Z r3 agent:wayfinder [claimed → resolved] ticket resolve content — resolved
