---
id: T-01M8EA6761NVQAG94S4S09Y06P
handle: T-0061
type: task
title: 'Wayfinder: tend the map and take the next ticket'
status: done
revision: 4
created: 2026-11-27T10:53:01.527357600Z
updated: 2026-11-27T11:55:47.203160400Z
author: agent:meta
refs:
  - id: T-01M841Q0G48G586BTY092HY2CY
    rel: depends-on
    handle: T-0046
group: p2b
role: author
template: work-on-task
labels:
  - no-code
inputs:
  - name: this
    glob: architecture/roadmap/tickets/111-detailing-the-wayfinder-invocation.md
  - name: follow-ups
    glob: architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md
  - name: report
    glob: architecture/roadmap/reviews/p2b-test-chart.md
  - name: adaptation
    glob: architecture/roadmap/tickets/107-detailing-the-setup-wayfinder-and-prototype-adaptation.md
  - name: grilling-adaptation
    glob: architecture/roadmap/tickets/106-detailing-the-grilling-adaptation.md
  - name: skills-rule
    glob: architecture/roadmap/tickets/062-adapted-upstream-skills.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
  - name: tracker-doc
    glob: plugins/core/skills/setup-matt-pocock-skills/issue-tracker-agent-tools.md
  - name: grilling
    glob: plugins/core/skills/grilling/SKILL.md
  - name: upstream
    glob: upstream/matt-pocock-skills/skills/engineering/wayfinder/SKILL.md
outputs:
  - path: plugins/core/skills/wayfinder/SKILL.md
  - path: plugins/core/skills/wayfinder/ADAPTATIONS.md
  - path: patches/wayfinder.patch
rework: 0
attempts: 0
blockers: []
---
Give the adapted wayfinder skill (`plugins/core/skills/wayfinder/SKILL.md`) three ways to be called, as [Detailing the test chart's follow-ups](architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md) items 5 and 6 decide (input `follow-ups`) and [Detailing the wayfinder invocation](architecture/roadmap/tickets/111-detailing-the-wayfinder-invocation.md) details (input `this`). This fixes findings 10 and 12 of the [P2b test chart](architecture/roadmap/reviews/p2b-test-chart.md) (input `report`): a session meant to maintain the Map claimed TICKET-0003 and grilled on it, and fog was graduated into a ticket without the human's confirmation and without a log on the Map. Change no other skill and not the tracker doc; the other wording fixes, grilling's author among them, are the next Task's (T-0062).

In the "Invocation" section ("Two modes" becomes three):

- **Chart the map**: unchanged (a loose idea).
- **Work through the map**: with a ticket (`/agent-tools-core:wayfinder MAP-0001 TICKET-0005`, or the ticket alone, whose Map is its `part-of` ref; a Map with a ticket of another Map is refused) or with the word `next`. A named ticket keeps upstream's order: load the Map, then `claim <TICKET> --revision n`. `<MAP> next` claims with `at-roadmap next <MAP> --claim`, `next` alone with `at-roadmap next --claim` over all active Maps; the Map of the claimed ticket is loaded afterwards (111 item 3). Upstream's "Otherwise take the first frontier ticket in order" goes. On the stops 14, 10 and 11 wayfinder tells the human what they mean, in the tracker doc's words (input `tracker-doc`), and stops; on 10 it also names `/agent-tools-core:wayfinder <MAP>` to tend the map and `at-roadmap reach`, the human's command. It never switches into tending by itself. The rest of the mode stays.
- **Tend the map** (new): with a Map only (`/agent-tools-core:wayfinder MAP-0001`), or without any argument (111 item 1): then wayfinder runs `at-roadmap next` without `--claim` and tends the Map of the ticket it returns; on 14 and 10 the first active Map in creation order; on 11 it says that every Map is reached or none is active, names the call for charting (`/agent-tools-core:wayfinder <idea>`) and stops. It names the Map it chose, title and Handle, and goes on without asking. Tending shows the Map (`show`) and its frontier, claims nothing, and asks the human what to do: create, wire or update tickets, graduate fog, withdraw, rule out, change the hand-kept sections. Every tending session hands grilling the Map as subject with the purpose "build the roadmap" (the existing "Handing over to grilling" section), also for a change the human asks for directly, so each change is a logged round; wayfinder writes the changes after the human has confirmed them, and "Parked points" applies. Graduating fog confirms each new ticket's kind, blockers and question with the human before `ticket create`, and clears the patch from Not yet specified. Tending resolves nothing and fires no research subagents: its closing message names the new research tickets, which a later `next` resolves (111 item 6).

Drop upstream's "A ticket is optional: without one, you pick the next decision, not the user". "Never resolve more than one ticket per session" stays. Keep the patch small: change the Invocation section and the sentences that refer to it ("Handing over to grilling" names "Tend the map" where it says "works the map itself"); everything else stays upstream's. Read upstream's file (input `upstream`) to see what changed; never edit it.

Add an entry to `plugins/core/skills/wayfinder/ADAPTATIONS.md` that says why, citing tickets 109 and 111: the test chart's finding 12 and the human's wish for an explicit `next`. Then regenerate the patch with `scripts/skills/refresh.sh` and run `scripts/skills/check.sh`, both through the Bash tool with `TMPDIR` set to the scratchpad (CLAUDE.md, Environment gotchas); never edit `upstream/` or `patches/` by hand. When the human asks for the commit after the review, commit through the Bash tool so the pre-commit hook runs (CLAUDE.md).

No test chart: `check.sh` is the check here, and T-0047's gate (c) calls `/agent-tools-core:wayfinder <MAP>` with the Map only and expects it to tend the map without claiming (109 item 12). Say in the finish summary which sentences of upstream changed.

## History

- 2026-11-27T10:53:01.500973000Z r1 agent:meta — created
- 2026-11-27T11:52:12.028461600Z r2 agent:meta — updated inputs, description
- 2026-11-27T11:54:18.430761000Z r3 agent:author [open → in-progress] — started
- 2026-11-27T11:55:01.102688800Z agent:author — Rewrote the Invocation section: three modes, Work through with a ticket or next, new Tend the map; Handing over to grilling names Tend the map.
- 2026-11-27T11:55:43.686023200Z agent:author — Added the ADAPTATIONS.md entry (tickets 109, 111); refresh.sh regenerated only patches/wayfinder.patch; check.sh: 6 skills consistent with upstream v1.3.2.
- 2026-11-27T11:55:47.203160400Z r4 agent:author [in-progress → done] — finished: Wayfinder now has three modes told apart by the call: upstream's 'Two modes' sentence, the Work through intro ('A ticket is optional') and steps 1 and 2 ('Otherwise take the first frontier ticket') changed, Tend the map is new, and Handing over to grilling names it; a reviewer should also read the call list at the top of Invocation and the exact at-roadmap calls, especially the fallback 'list --type map --filter status = active' for the first active Map.
