---
id: TICKET-01MB19ESDRDJHN101XA25RCQNM
handle: TICKET-0188
type: ticket
title: Detailing the mode of a Run
status: resolved
revision: 3
created: 2026-12-29T16:17:11.612048762Z
updated: 2026-12-29T16:17:14.205052251Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: details
    handle: TICKET-0184
kind: detail
tasks:
  - T-0140
  - T-0145
gist: '`start` records the mode of the Run as `run-mode`, removed when the Run ends;
  `interaction` shows the mode for the next step; the Prompts follow `run-mode` during
  a Run.'
resolved: 2026-12-29T16:17:14.196200044Z
---
# Detailing the mode of a Run

## Question

In which field does `start` record the mode of the Run ([Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 4), how is it shown beside `interaction`, and which of the two do the Prompts follow?

## Resolution

Settled with the human on 2026-12-29 in the Preflight of T-0140. Pins down [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 4, without amending it.

1. **The field `run-mode`**: `start` of every Stage writes the mode that applies, as set (`co-work`, `supported` or `automatic`; `co-work` for a `roadmap` Task). It is removed when the Run ends, however it ends.
2. **Beside `interaction`**: `interaction` keeps showing the mode that applies to the next step, also after a change during the Run. `show` and the Prompt data carry both.
3. **The Prompts follow `run-mode`** while a Run is in progress, and `interaction` otherwise. Whether the human takes part follows from `run-mode` and the `task-type` as in [Detailing what interaction shows](TICKET-0186-detailing-what-interaction-shows.md) item 2.
4. **The cut**: T-0140 builds the field, T-0145 uses it in the Prompts, together with [Consult Levels without the human](TICKET-0187-consult-levels-without-the-human.md).

## History

- 2026-12-29T16:17:11.562482831Z r1 agent:coder ticket create content — created
- 2026-12-29T16:17:12.902887504Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-29T16:17:14.199229095Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
