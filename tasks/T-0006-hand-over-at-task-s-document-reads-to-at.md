---
id: T-01M75EDCE4NE9V01FH8R9DRF5S
handle: T-0006
type: task
title: Hand over at-task's Document reads to at-doc
status: open
revision: 2
created: 2026-11-11T13:57:58.872773500Z
updated: 2026-11-12T09:19:56.999298200Z
author: agent:meta
refs:
  - id: T-01M75EDBXVBS4069041CR026AX
    rel: depends-on
group: p2
role: coder
rework: 0
attempts: 0
blockers: []
---
Add a port Documents to at-task whose adapter runs at-doc (find, show, approve) as a child process; at-task stops reading docs/ through DocumentStore and approves Findings through at-doc. See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'.

## History

- 2026-11-11T13:57:58.848197800Z agent:meta — created
- 2026-11-12T09:19:56.984342300Z agent:meta — updated depends-on, description
