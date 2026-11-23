---
id: T-01M841Q0G48G586BTY092HY2CY
handle: T-0046
type: task
title: Test-chart a Roadmap with wayfinder
status: open
revision: 1
created: 2026-11-23T11:12:30.229042000Z
updated: 2026-11-23T11:12:30.229042000Z
author: agent:meta
refs:
  - id: T-01M841PYFVEQ939C1F1S5ZVH9H
    rel: depends-on
group: p2b
role: author
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/076-detailing-p2b.md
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
Meet the 'done when' of [A tracker doc for the wayfinder skill](architecture/roadmap/tickets/060-a-tracker-doc-for-the-wayfinder-skill.md) (input `tracker`) as [Detailing P2b](architecture/roadmap/tickets/076-detailing-p2b.md) item 8 decides (input `decision`): in a scratch Workspace outside the repository, with the adapted skills installed from the local marketplace, one wayfinder session with the human charts a small test Roadmap on a neutral topic and works one ticket of each kind (`research` with a Research Note, `prototype`, `grilling`, `errand`) through it, including a `rule-out` and a `ticket withdraw`. Write `architecture/roadmap/reviews/p2b-test-chart.md`: what was run, what in the skills' vocabulary did not fit, and proposed follow-ups (as findings to decide, not changes made). This repository's Roadmap is not touched.

## History

- 2026-11-23T11:12:30.207066400Z agent:meta — created
