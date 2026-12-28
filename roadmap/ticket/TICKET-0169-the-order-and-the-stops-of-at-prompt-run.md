---
id: TICKET-01MAQQ306JV5460H6VVD8D3DD6
handle: TICKET-0169
type: ticket
title: The order and the stops of at-prompt-runner next
status: resolved
revision: 3
created: 2026-12-25T23:03:01.077897377Z
updated: 2026-12-25T23:03:04.009748008Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
    rel: amends
    handle: TICKET-0117
  - id: TICKET-01M8EGSPY9QF98G6EVNN0PNS07
    rel: amends
    handle: TICKET-0040
  - id: ADR-01M8TWYB8VP65FGSC8XR83F7G9
    rel: derives-from
    handle: ADR-0010
  - id: ADR-01M8TWYME05G6FZ66X4Z7HG8Q9
    rel: derives-from
    handle: ADR-0011
kind: grilling
gist: '`at-prompt-runner next` in detail: a Blocker''s ticket first, then a ready
  Task, then awaited and glob-matched tickets, then the frontier, last the Map; agent-driven
  tickets go out before human-driven ones, also under an open Blocker; 14 when only
  claimed tickets are left; the housekeeping of `at-task next` takes place; a second
  in-process call returns a callee''s stop.'
resolved: 2026-12-25T23:03:03.998526444Z
---
# The order and the stops of at-prompt-runner next

## Question

Raised in the Preflight of T-0129 (2026-12-26). [One next across Tasks and tickets](TICKET-0117-one-next-across-tasks-and-tickets.md) puts every ticket that concerns a not-done Task before a ready Task, while [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 8 lets an awaited ticket hold up only its Task, and the Group's Task has only a Blocker's ticket come first. It leaves open what an open Blocker with an agent-driven ticket does ([ADR 0010](../../docs/adr/ADR-0010-a-single-open-blocker-stops-all-processi.md)), whether an agent-driven ticket behind a human-driven one is handed out, what a claimed ticket means for the exit code, and whether `next` may do the housekeeping of `at-task next`. And `next` must read the stops of `at-task next` and `at-roadmap frontier`, which an in-process call turns into exit 1 ([In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md) item 6). How does `at-prompt-runner next` settle these?

## Resolution

Decided with the human on 2026-12-26 in the Preflight of T-0129; built in T-0129. Amends [One next across Tasks and tickets](TICKET-0117-one-next-across-tasks-and-tickets.md) (items 3 to 5) and [In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md) (item 6).

1. **Reading a stop**: beside `InvocationContext.call` there is a second method that returns either the response body or the stop with its reason and data. `call` stays as it is: a stop is still exit 1 there. `at-workspace status` (T-0130) can use it too.
2. **The order**: (1) the tickets an open Blocker names; (2) a ready Task (`at-task next`); (3) the tickets a not-done Task `awaits` or an input glob of it matches; (4) once the Task List is empty, the rest of the Map's frontier; (5) the Map. In every step a ticket's own blockers come before it. The sentence on this order in [ADR 0011](../../docs/adr/ADR-0011-deciding-is-kept-apart-from-implementing.md) is outdated by it; Close P6 (T-0135) takes care of it.
3. **A Blocker and an agent-driven ticket**: an agent-driven ticket an open Blocker names is handed out (exit 0), also beside other open Blockers: researching the question does not build past it. In every other case an open Blocker stops with exit 10, listing all open Blockers, one whose ticket is decided already included, since the human still has to resolve the Blocker.
4. **Agent-driven before human-driven**: within a step the first takeable agent-driven ticket is handed out, also when a human-driven one comes before it. Only when just human-driven ones are left does the step stop with exit 10, listing them all.
5. **A claimed ticket**: exit 14 when claimed tickets are all that is left to wait for, exit 10 as soon as the human can act on anything else.
6. **"Only shows"** means that `next` neither claims nor starts what it hands out. The housekeeping of `at-task next` (expired Leases, a stale Preflight Pin, a Blocker on a Task that does not render, Set generators, Loops and Update Tasks) and of `at-roadmap frontier` (expired Leases) takes place, and the help text says so.

## History

- 2026-12-25T23:03:01.024510473Z r1 agent:coder ticket create content — created
- 2026-12-25T23:03:02.466683009Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-25T23:03:04.001964415Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
