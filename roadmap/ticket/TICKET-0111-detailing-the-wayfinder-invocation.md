---
id: TICKET-01M8EGSPYNYMKD33JX4SWTFY8K
handle: TICKET-0111
type: ticket
title: Detailing the wayfinder invocation
status: resolved
revision: 1
created: 2026-11-27T12:48:31.701850900Z
updated: 2026-11-27T12:48:31.701850900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYNGVQQPBSPRJ2N3S2T
    rel: depends-on
    handle: TICKET-0109
  - id: TICKET-01M8EGSPYNGVQQPBSPRJ2N3S2T
    rel: amends
    handle: TICKET-0109
kind: grilling
gist: 'T-0061: a call without argument tends the Map `next` returns, else the first
  active Map, and stops when every Map is reached; a ticket alone names its Map; `next`
  claims before the Map is loaded; on stop 10 wayfinder names tending and `reach`
  and stops; tending always grills with the Map as subject and fires no research subagents;
  T-0061 commits only on the human''s word.'
resolved: 2026-11-27T12:48:31.631499800Z
---
# Detailing the wayfinder invocation

## Question

[Detailing the test chart's follow-ups](TICKET-0109-detailing-the-test-chart-s-follow-ups.md) items 5 and 6 give T-0061 wayfinder's three ways to be called: chart the map with a loose idea, work through the map with a ticket or `next`, tend the map with a Map only. Reading the skill, the tracker doc and `at-roadmap next` left open: what a call without any argument does, whether a ticket alone is enough, in which order `next` claims and loads the Map, what wayfinder says when `next` stops, how tending logs a change the human asks for directly, whether tending fires research subagents, and how the Task's commit sentence fits the p2b Group rule.

## Resolution

Grilled with the human on 2026-11-27. This ticket details and amends 109 item 5. No new term, no ADR.

1. **No argument**: `/agent-tools-core:wayfinder` alone tends a Map, like a call with a Map only. It runs `at-roadmap next` without `--claim` and tends the Map of the ticket it returns. `next` names no Map when it stops, so on 14 (busy) and 10 (waiting for the human) wayfinder tends the first active Map in creation order, the order `next` walks the Maps in; 10 with only fog left is the case tending exists for. On 11 (every Map reached, or none active) it says so, names the call for charting (`/agent-tools-core:wayfinder <idea>`) and stops. Either way it names the Map it chose, title and Handle, and goes on without asking: tending claims nothing.
2. **A ticket alone** (`/agent-tools-core:wayfinder TICKET-0005`) works through the map; the Map is the ticket's `part-of` ref. A Map with a ticket of another Map is refused.
3. **Order with `next`**: `at-roadmap next [<MAP>] --claim` claims first; wayfinder then loads the Map of the claimed ticket, since `next` alone names no Map beforehand. A named ticket keeps upstream's order: load the Map, then `claim <TICKET> --revision n`. Upstream's "Otherwise take the first frontier ticket in order" goes.
4. **When `next` stops**: wayfinder tells the human what 14, 10 or 11 means, in the tracker doc's words, and stops. On 10 it also names the two ways on: `/agent-tools-core:wayfinder <MAP>` to tend the map (graduate fog), or `at-roadmap reach`, the human's command. It never switches into tending by itself.
5. **Tending always grills**: every tending session hands grilling the Map as subject with the purpose "build the roadmap", also for a change the human asks for directly (withdrawing a ticket, say), so each change is a logged round with its reason. Wayfinder writes the changes after the human has confirmed them; "Parked points" applies to what grilling parks.
6. **No research subagents while tending**: tending resolves nothing, so it fires no subagent for a research ticket it creates. Its closing message names the new research tickets, and a later `next` claims and resolves them, as for research tickets that working through the map surfaces. Only charting fires them at once.
7. **Commit only on the human's word**: T-0061 commits through the Bash tool, so the pre-commit hook runs, when the human asks for the commit after the review, as the p2b Group says.
8. **Upstream as input**: T-0061 reads upstream's `SKILL.md` (`upstream/matt-pocock-skills/skills/engineering/wayfinder/SKILL.md`) to name in its finish summary which of upstream's sentences changed; it never edits it.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/111-detailing-the-wayfinder-invocation.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.631499800Z r1 agent:author — imported
