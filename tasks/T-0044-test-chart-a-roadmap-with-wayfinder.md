---
id: T-01M7WX4ZV8N21FMHXHKBP5M77W
handle: T-0044
type: task
title: Test-chart a Roadmap with wayfinder
status: open
revision: 1
created: 2026-11-20T16:38:04.415827400Z
updated: 2026-11-20T16:38:04.415827400Z
author: agent:meta
refs:
  - id: T-01M7WX4XXHK7VPGBW12SDAAAZ5
    rel: depends-on
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/075-detailing-p2b.md
  - name: tracker
    glob: architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
outputs:
  - path: architecture/roadmap/reviews/p2b-test-chart.md
rework: 0
attempts: 0
blockers: []
---
Meet the 'done when' of [A tracker doc for the wayfinder skill](architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md) (input `tracker`) as [Detailing P2b](architecture/roadmap/tickets/075-detailing-p2b.md) item 7 decides (input `decision`): in a scratch Workspace outside the repository, with the adapted skills installed from the local marketplace, one wayfinder session with the human charts a small test Roadmap on a neutral topic and works one ticket of each kind (`research`, `prototype`, `grilling`, `errand`) through it, including a `rule-out` and a `ticket withdraw`. Write `architecture/roadmap/reviews/p2b-test-chart.md`: what was run, what in the skill's vocabulary did not fit, and proposed follow-ups (as findings to decide, not changes made). This repository's Roadmap is not touched.

## History

- 2026-11-20T16:38:04.388983100Z agent:meta — created
