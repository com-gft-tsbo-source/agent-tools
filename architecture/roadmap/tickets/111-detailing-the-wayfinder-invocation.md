---
id: 111
title: Detailing the wayfinder invocation
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [109]
---

## Question

[Detailing the test chart's follow-ups](109-detailing-the-test-chart-follow-ups.md) items 5 and 6 give T-0061 wayfinder's three ways to be called: chart the map with a loose idea, work through the map with a ticket or `next`, tend the map with a Map only. Reading the skill, the tracker doc and `at-roadmap next` left open: what a call without any argument does, whether a ticket alone is enough, in which order `next` claims and loads the Map, what wayfinder says when `next` stops, how tending logs a change the human asks for directly, whether tending fires research subagents, and how the Task's commit sentence fits the p2b Group rule.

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
