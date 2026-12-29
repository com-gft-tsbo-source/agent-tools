---
id: TICKET-01MB15C27JWC6X84SFDFQAM22G
handle: TICKET-0186
type: ticket
title: Detailing what interaction shows
status: resolved
revision: 3
created: 2026-12-29T15:05:48.022813260Z
updated: 2026-12-29T15:05:50.556045719Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: details
    handle: TICKET-0183
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: details
    handle: TICKET-0184
kind: detail
tasks:
  - T-0139
  - T-0140
  - T-0143
  - T-0145
  - T-0146
gist: '`interaction.mode` shows the mode as set; a Task also gets the derived `human:
  true|false`; a `roadmap` Task shows `co-work` with source `task`.'
resolved: 2026-12-29T15:05:50.547946441Z
---
# Detailing what interaction shows

## Question

What does the derived `interaction` of [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 2 show for `supported` on an ordinary Task and for a `roadmap` Task, and how do the later Tasks of P6b learn whether the human takes part?

## Resolution

Settled with the human on 2026-12-29 in the Preflight of T-0139. Pins down [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 2 and [Interaction Modes](TICKET-0183-interaction-modes.md) items 3 and 9, without amending them.

1. **The mode as set**: `interaction.mode` shows the mode that was set, so `supported` on an ordinary Task shows `supported`, not `automatic`.
2. **Whether the human takes part**: on a Task, `interaction` also has the derived `human: true|false`: `true` under `co-work`, `true` under `supported` for the `task-type` `group-detail`, `group-review` and `group-close`, else `false`. The approval, the review, `next` and the Prompts read it instead of working it out again. A Group has no `human`, since it depends on the Task.
3. **A `roadmap` Task** shows `co-work` with the source `task`, whatever is set on it, its Group or in the config, since its own `task-type` causes it; `human` is `true`.
4. **The cut**: T-0139 builds the three values and hands them to `at-template` as `.task.interaction`; T-0140 and T-0143 use them in `at-task`, T-0145 and T-0146 in the Prompts.

## History

- 2026-12-29T15:05:47.961522827Z r1 agent:coder ticket create content — created
- 2026-12-29T15:05:49.293694993Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-29T15:05:50.550237914Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
