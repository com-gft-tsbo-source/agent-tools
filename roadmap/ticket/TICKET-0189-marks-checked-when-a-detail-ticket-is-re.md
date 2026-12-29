---
id: TICKET-01MB1CMEH9CXKY3E7EA1WAA84S
handle: TICKET-0189
type: ticket
title: Marks checked when a Detail ticket is resolved
status: resolved
revision: 3
created: 2026-12-29T17:12:42.798002632Z
updated: 2026-12-29T17:12:45.345793204Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: amends
    handle: TICKET-0184
kind: grilling
gist: '`ticket resolve --session` refuses (exit 5) a Resolution whose numbered items
  lack their marks, since a resolved ticket is frozen; `lint` keeps warning by the
  same rules.'
resolved: 2026-12-29T17:12:45.337791851Z
---
# Marks checked when a Detail ticket is resolved

## Question

Does `at-roadmap ticket resolve --session` check that each numbered item of the Resolution carries its mark, or does only `lint` find a missing one, when the ticket is already frozen?

## Resolution

Settled with the human on 2026-12-29 in the Preflight of T-0142. Amends [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) item 9, which left missing marks to a `lint` warning only.

1. **`ticket resolve` refuses**: with `--session`, it checks the Resolution by the rules `lint` uses for the marks of a Detail ticket and refuses it with exit 5, writing nothing, when one is broken. A resolved ticket is frozen, so a mark missing then could never be added.
2. **`lint` still warns** by the same rules, for a file changed by hand.
3. **Without `--session`** nothing is checked: a Detail ticket resolves as before.

## History

- 2026-12-29T17:12:42.747495481Z r1 agent:coder ticket create content — created
- 2026-12-29T17:12:44.097209909Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-29T17:12:45.340228203Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
