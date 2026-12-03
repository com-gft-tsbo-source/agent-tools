---
id: TICKET-01M8VPN4MQR3FE67KPW9H3ZMQH
handle: TICKET-0131
type: ticket
title: 'Detailing T-0072: the preflight-task template and the Stage''s Prompt'
status: resolved
revision: 4
created: 2026-12-02T15:41:00.978211700Z
updated: 2026-12-03T13:21:04.635072400Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: detail
gist: 'Detailing T-0072: render renders the Execute Prompt first and hands it to preflight-task
  as .execute; the Preflight Prompt for a draft or in-progress Preflight and an open
  Task with a missing or stale Pin, read-only; .task gains revision, stage and the
  resolved preflight block; one helper for a Task with a prompt switches the default
  on, tests outside the Preflight use --no-preflight.'
resolved: 2026-12-02T15:41:42.213273900Z
tasks:
  - T-0072
  - T-0073
---
# Detailing T-0072: the preflight-task template and the Stage's Prompt

## Question

How T-0072 builds the template preflight-task and the rendering by Stage of TICKET-0120 item 10 and TICKET-0033 item 8 where they, TICKET-0121, TICKET-0122 and TICKET-0128 leave the implementation open, and what of it T-0073 relies on.

## Resolution

Grilled with the human on 2026-12-02 (Task T-0072, purpose detail; not recorded, as a Task's session is not). Details the Tasks T-0072 and T-0073 of Group `p3`. Like [Detailing T-0070](TICKET-0128-detailing-t-0070-the-preflight-block-and.md), this is a `grilling` ticket "Detailing …" as the Detail step of `CLAUDE.md` still says, and T-0076 migrates it with the others. It pins down the implementation of [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 1 and 10, [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) item 8, [The Preflight in P3: existing Tasks and the block](TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) items 1 and 3 and [Detailing P3](TICKET-0122-detailing-p3.md) item 6, without amending them. The human hand-off of the approve hint is decided in [Human hand-offs in Prompt Templates](TICKET-0130-human-hand-offs-in-prompt-templates.md). The points that concern T-0072 alone are in its description.

1. **Including the Task's Prompt**: the engine's `template` action takes a literal name only, as in Go. So `render` first renders the Execute template (the Task's `template`) with the same data and hands its text to the Preflight template as `.execute`, which `preflight-task` prints with `{{ .execute }}`. No new engine function; the Preflight Prompt includes whatever template the Task has.
2. **Which state renders which Prompt**: the block's `template` renders for a Task that has a Preflight and is `draft` with `stage: preflight` or `in-progress` with `stage: preflight`, and for an `open` Task with a Preflight whose Pin is missing or stale, i.e. one that `next` or `start` would send to `draft`; `render` checks that read-only and writes nothing. Every other state renders the Task's `template`, `awaiting-approval` included, since its next Run is Execute. For the Preflight Stage the `{role}` placeholder of the Template Search Path takes the block's resolved `role`.
3. **The data of a Task's Prompt**: the port `TaskPrompts` returns the Stage's template and role in `PromptData`. `.task` gains `revision`, `stage` (the Stage being rendered) and `preflight` (the resolved block, absent without a Preflight), so a template branches on `approve` and names the revision without reading the file.
4. **Switching the default on**: one domain helper says whether a Task has a prompt (type `task`, no `command`, no `update`) and replaces the inlined checks; a Task has a Preflight when it has a prompt and no `preflight: none`. `create` makes such a Task a `draft` with `stage: preflight`, Loop instances get the default block, and `show` and JSON print the resolved default block. CLI tests whose subject is not the Preflight create their Tasks with `--no-preflight` through their helpers; a `--draft` Task without a Preflight is `--draft --no-preflight`, as 0121 item 3 says. The switch is T-0072's last step (0122 item 6).

## History

- 2026-12-02T15:41:00.908501400Z r1 agent:meta ticket create content — created
- 2026-12-02T15:41:06.193274700Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-02T15:41:42.217807500Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
- 2026-12-03T13:21:04.628561200Z r4 agent:meta ticket update content {kind, tasks} — updated
