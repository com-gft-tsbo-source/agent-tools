---
id: TICKET-01M8VAA38WWN8HVR4JSZ4MMC0P
handle: TICKET-0125
type: ticket
title: Detailing the History line
status: resolved
revision: 4
created: 2026-12-02T12:05:16.213936100Z
updated: 2026-12-03T13:20:58.469498800Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: detail
gist: 'Detailing the History line (T-0067, T-0071): the class word anchors a structured
  line, ''known'' means marked; common holds no registry, each Tool declares its operations
  as constants.'
resolved: 2026-12-02T12:05:18.434666900Z
tasks:
  - T-0067
  - T-0071
---
# Detailing the History line

## Question

Raised while detailing T-0067. The Detailing ticket of P3, [Detailing P3](TICKET-0122-detailing-p3.md) item 3, says a History line is structured only when its operation is known. Known to whom: must `common` hold a registry of every Tool's operations, or does the line mark itself? T-0067 writes the line and T-0071 reads its class for the Preflight Pin.

## Resolution

Grilled with the human on 2026-12-02 while detailing T-0067 (a Task, so the session is not recorded). Details T-0067 and T-0071; the kind `detail` does not exist yet, so this is a `grilling` ticket "Detailing …" as [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) item 10 says. It reads [Detailing P3](TICKET-0122-detailing-p3.md) item 3 without amending it.

1. **The class word anchors the line**: after the author, the Run and the transition, everything up to the token `content` or `lifecycle` is the operation (one or more words), then an optional `{…}`, then ` — ` and the message. "Its operation is known" means the line carries a class marker. An old line cannot collide: its head holds only instant, revision, author, Run and transition, none with a space inside.
2. **No registry in `common`**: `History` knows no Tool's operations. Each Tool declares its operations as constants (name and class) and passes one to every line it writes; the parser accepts any operation followed by a class word.
3. **What T-0071 relies on**: the parsed entry of a line gives its revision and whether it is `content` (an unmarked line is); the Pin's staleness reads only these.

## History

- 2026-12-02T12:05:16.150893100Z r1 agent:meta — created
- 2026-12-02T12:05:17.331490400Z r2 agent:meta [open → claimed] — claimed
- 2026-12-02T12:05:18.438666400Z r3 agent:meta [claimed → resolved] — resolved
- 2026-12-03T13:20:58.460063900Z r4 agent:meta ticket update content {kind, tasks} — updated
