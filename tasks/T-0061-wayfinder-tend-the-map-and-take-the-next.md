---
id: T-01M8EA6761NVQAG94S4S09Y06P
handle: T-0061
type: task
title: 'Wayfinder: tend the map and take the next ticket'
status: open
revision: 1
created: 2026-11-27T10:53:01.527357600Z
updated: 2026-11-27T10:53:01.527357600Z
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
outputs:
  - path: plugins/core/skills/wayfinder/SKILL.md
  - path: plugins/core/skills/wayfinder/ADAPTATIONS.md
  - path: patches/wayfinder.patch
rework: 0
attempts: 0
blockers: []
---
Give the adapted wayfinder skill (`plugins/core/skills/wayfinder/SKILL.md`) three ways to be called, as [Detailing the test chart's follow-ups](architecture/roadmap/tickets/109-detailing-the-test-chart-follow-ups.md) items 5 and 6 decide (input `this`). This fixes findings 10 and 12 of the [P2b test chart](architecture/roadmap/reviews/p2b-test-chart.md) (input `report`): a session meant to maintain the Map claimed TICKET-0003 and grilled on it, and fog was graduated into a ticket without the human's confirmation and without a log on the Map. Change no other skill and not the tracker doc; the other wording fixes are the next Task's.

In the "Invocation" section:

- **Chart the map**: unchanged (a loose idea).
- **Work through the map**: only with a ticket (`/agent-tools-core:wayfinder MAP-0001 TICKET-0005`) or with the word `next`. `<MAP> next` claims the next ticket of that Map with `at-roadmap next <MAP> --claim`; `next` alone runs `at-roadmap next --claim` over all active Maps. On the stops 14, 10 and 11 it tells the human what they mean, in the tracker doc's words (input `tracker-doc`), and stops. The rest of the mode stays.
- **Tend the map** (new): with a Map only (`/agent-tools-core:wayfinder MAP-0001`). Show the Map (`show`) and its frontier, claim nothing, and ask the human what to do: create, wire or update tickets, graduate fog, withdraw, rule out, change the hand-kept sections. Hand grilling the Map as subject with the purpose "build the roadmap" (the existing "Handing over to grilling" section), so the rounds are logged on the Map. Graduating fog confirms each new ticket's kind, blockers and question with the human before `ticket create`, and clears the patch from Not yet specified. Tending resolves nothing.

Drop upstream's "A ticket is optional: without one, you pick the next decision, not the user". "Never resolve more than one ticket per session" stays. Keep the patch small: change the Invocation section and the sentences that refer to it ("Handing over to grilling" names "Tend the map" where it says "works the map itself"); everything else stays upstream's.

Add an entry to `plugins/core/skills/wayfinder/ADAPTATIONS.md` that says why: the test chart's finding 12 and the human's wish for an explicit `next`. Then regenerate the patch with `scripts/skills/refresh.sh` and run `scripts/skills/check.sh`, both through the Bash tool with `TMPDIR` set to the scratchpad (CLAUDE.md, Environment gotchas); never edit `upstream/` or `patches/` by hand. Commit through the Bash tool so the pre-commit hook runs.

No test chart: `check.sh` is the check here, and T-0047's gate (c) calls `/agent-tools-core:wayfinder <MAP>` with the Map only and expects it to tend the map without claiming (109 item 12). Say in the finish summary which sentences of upstream changed.

## History

- 2026-11-27T10:53:01.500973000Z r1 agent:meta — created
