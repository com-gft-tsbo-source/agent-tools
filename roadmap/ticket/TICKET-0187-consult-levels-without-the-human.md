---
id: TICKET-01MB19EN8WHTWWRK99TZDP8XBJ
handle: TICKET-0187
type: ticket
title: Consult Levels without the human
status: resolved
revision: 3
created: 2026-12-29T16:17:07.360755243Z
updated: 2026-12-29T16:17:09.907477243Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: amends
    handle: TICKET-0184
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: amends
    handle: TICKET-0080
kind: grilling
gist: 'Without the human the Interaction Mode of the Run overrides the Consult Levels:
  `finish` asks for no Dialogue under `required`, `consult` is refused; the stored
  levels stay.'
resolved: 2026-12-29T16:17:09.899619374Z
---
# Consult Levels without the human

## Question

What do the Consult Levels of [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) mean for a Run whose Interaction Mode is without the human? Under `required` its `finish` is refused without a Dialogue, so the Run could never end properly, and `consult` would leave the Task `awaiting-human` although no interaction is wanted. Neither [Interaction Modes](TICKET-0183-interaction-modes.md) nor [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) says.

## Resolution

Settled with the human on 2026-12-29 in the Preflight of T-0140. Amends [Interaction Modes in the Tools](TICKET-0184-interaction-modes-in-the-tools.md) (item 4) and [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) (items 7 and 8). Built in P6b.

1. **The mode overrides the Consult Levels**, as it overrides `review: human` and `approve: human`: in a Run whose recorded mode means without the human, `finish` asks for no Dialogue under `required`, and `consult` is refused (exit 5) under every level, pointing to `log` for a decision and to a Blocker for what the Agent may not decide.
2. **The stored levels do not change.** With the human they apply as before.
3. **The mode is the Run's**, as `start` recorded it; a change of the mode during the Run changes neither.

Rejected: a `consult` block the human set counts in every mode; `automatic` would then still stop for the human outside a Blocker.

## History

- 2026-12-29T16:17:07.301182487Z r1 agent:coder ticket create content — created
- 2026-12-29T16:17:08.615689570Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-29T16:17:09.901938070Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
