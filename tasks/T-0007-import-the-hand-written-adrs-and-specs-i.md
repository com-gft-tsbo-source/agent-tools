---
id: T-01M75EDCXD8AD9V8753ZR81695
handle: T-0007
type: task
title: Import the hand-written ADRs and specs into docs/
status: open
revision: 6
created: 2026-11-11T13:57:59.358026500Z
updated: 2026-11-17T09:25:30.493790Z
author: agent:meta
refs:
  - id: T-01M75EDBCCSNPX4FMGYVZZPX23
    rel: depends-on
  - id: T-01M75EDBXVBS4069041CR026AX
    rel: depends-on
group: p2
role: coder
rework: 0
attempts: 0
blockers: []
template: work-on-task
outputs: []
review: human
---
Move architecture/adr/* (and any hand-written specs) into docs/ with at-spec import; update the links in VISION, README and the phase files in the same change (closed tickets keep theirs); afterwards ADRs and specs are created only through at-spec. See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'.

## History

- 2026-11-11T13:57:59.337450900Z agent:meta — created
- 2026-11-12T09:19:57.476864800Z agent:meta — updated depends-on, description
- 2026-11-12T11:27:11.271522100Z agent:meta — updated template
- 2026-11-12T11:28:14.306364600Z agent:meta — updated outputs
- 2026-11-12T12:24:52.465089400Z agent:coder — updated review
- 2026-11-17T09:25:30.493790Z agent:meta — updated outputs
