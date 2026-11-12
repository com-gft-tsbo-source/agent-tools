---
id: T-01M78BK2PT177AQ4FAF196WYGE
handle: T-0015
type: task
title: Refuse a draft Review Report in review submit
status: open
revision: 2
created: 2026-11-12T17:06:23.066309800Z
updated: 2026-11-12T17:06:40.092395700Z
author: agent:meta
refs:
  - rel: depends-on
    id: T-01M75EDBXVBS4069041CR026AX
  - rel: depends-on
    id: T-01M75EDCE4NE9V01FH8R9DRF5S
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - glob: tools/task/**
rework: 0
attempts: 0
blockers: []
order: 6.5
---
at-task review submit refuses a Review Report whose status is draft (exit 5), for both verdicts; review or approved is enough. The message names at-doc submit <Handle> --revision n. at-task reads the status through the port Documents (at-doc show) and never changes the Review Report. Test it end to end through at-doc, including the md output of the refusal. See 'Submitting a Review Report' (architecture/roadmap/tickets/030-submitting-a-review-report.md) and architecture/roadmap/phase-2-specs-and-documents.md, deliverable 6.

## History

- 2026-11-12T17:06:23.058517300Z agent:meta — created
- 2026-11-12T17:06:40.083941800Z agent:meta — moved after T-0006
