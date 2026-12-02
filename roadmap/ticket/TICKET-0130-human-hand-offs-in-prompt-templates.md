---
id: TICKET-01M8VPMYZP3PT3N4DHJEAHSDPJ
handle: TICKET-0130
type: ticket
title: Human hand-offs in Prompt Templates
status: resolved
revision: 3
created: 2026-12-02T15:40:55.159019600Z
updated: 2026-12-02T15:41:41.149329600Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
kind: grilling
gist: a Prompt Template may name a human command only as a hand-off the Agent asks
  of the human, written `! at-…`; lint accepts that form and still rejects a human
  command anywhere else.
resolved: 2026-12-02T15:41:41.136753100Z
---
# Human hand-offs in Prompt Templates

## Question

The Preflight Prompt asks the human to run `! at-task approve <task> --revision n` at the end of its grilling (TICKET-0120 item 10), but a Prompt Template may use only Agent Commands (TICKET-0007) and at-template lint rejects a human command in its text. How does a Prompt Template name a command it asks the human to run?

## Resolution

Grilled with the human on 2026-12-02 while detailing T-0072 (Task T-0072, purpose detail; not recorded, as a Task's session is not). Amends [Task model](TICKET-0007-task-model.md) (the Agent Command pattern: "Prompt Templates may use only Agent Commands"). No new term. Built by T-0072.

1. **A hand-off to the human**: a Prompt Template may name a human command only as a step it asks the human to run in the session, written with the session's command prefix: "`! at-task approve <task> --revision n`". The Agent never runs it itself; the `!` marks it as the human's own action.
2. **Lint**: `at-template lint` accepts a human command in that form (a backticked `! at-<tool> <command>`) and still rejects a human command anywhere else in a template's text. `agent-commands` in the frontmatter lists Agent Commands only, as before.
3. **Considered**: a frontmatter list `human-commands`, and wording the hint so that it escapes the lint's pattern. The `!` form needs no new field and is what the human types anyway ([Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 10).

## History

- 2026-12-02T15:40:55.114983000Z r1 agent:meta ticket create content — created
- 2026-12-02T15:41:05.099636300Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-02T15:41:41.141758400Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
