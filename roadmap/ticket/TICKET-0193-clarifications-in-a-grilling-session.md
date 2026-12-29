---
id: TICKET-01MB1QWQ7QQKEBFS8843S67F7E
handle: TICKET-0193
type: ticket
title: Clarifications in a grilling session
status: resolved
revision: 3
created: 2026-12-29T20:29:28.187200694Z
updated: 2026-12-29T20:29:47.029469780Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYNPV5T2VP4EMJK9EPN
    rel: amends
    handle: TICKET-0106
kind: grilling
gist: a session on a Task is recorded by the caller of `grilling`, as Clarifications;
  an earlier Clarification on a point that is asked again is presented as an additional
  option where it differs from the recommendation, in place of being taken as settled;
  `detailing` keeps it as settled.
resolved: 2026-12-29T20:29:47.023446585Z
---
# Clarifications in a grilling session

## Question

TICKET-0192 has the caller of grilling record a Task's decisions as Clarifications, while TICKET-0106 item 3 has Tasks grilled without recording. Who records a session on a Task, and what does grilling do with the Clarifications a Task already has?

## Resolution

Settled with the human on 2026-12-29 in the Preflight of T-0150, which builds it with [Clarifications in the Task file](TICKET-0192-clarifications-in-the-task-file.md). Amends [Detailing the grilling adaptation](TICKET-0106-detailing-the-grilling-adaptation.md) items 3 and 5. No new term, no ADR.

1. **Who records**: a session on a Task is recorded by the caller of `grilling`, each decision as a Clarification as soon as it is settled; the skill says so at the start and records nothing in the Task itself. Groups and Sets stay unrecorded. Tickets and Maps are recorded as before.
2. **Earlier Clarifications**: `grilling` reads the Clarifications of its Task before the first round. It does not take them as settled for a point it asks: where the earlier decision differs from its recommendation, it presents the earlier one as an additional option.
3. **What is asked again**: only a point the session raises again, because its reason or an input changed or a finding touches it, not every recorded one. At the start the skill names the Clarifications it read and does not ask about, so that the human can reopen any of them.
4. **The mark**: choosing the earlier decision over a different recommendation is `user`, with the recommendation as the rejected proposal. Accepting a recommendation that equals the earlier decision is `agent`.
5. **`detailing`** shows options to nobody and keeps taking earlier decisions as settled. A point that is open again it decides anew, weighing the earlier decision as an alternative; where it departs from one marked `user`, its reason says why.

Rejected: taking every Clarification as settled unless the caller reopens it; asking every recorded decision again in each Preflight.

## History

- 2026-12-29T20:29:28.129515094Z r1 agent:coder ticket create content — created
- 2026-12-29T20:29:45.729207371Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-29T20:29:47.023847789Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
