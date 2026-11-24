---
id: T-01M86XGCM0QR86KKF29MGVAQXN
handle: T-0052
type: task
title: Check the reviews Pin in review submit
status: open
revision: 2
created: 2026-11-24T13:56:42.257414600Z
updated: 2026-11-24T13:57:02.124191600Z
author: agent:meta
refs:
  - id: T-01M86XG030EQDD2S0Q2RF35TQT
    rel: depends-on
    handle: T-0051
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md
  - name: review-exe
    glob: architecture/roadmap/tickets/053-the-review-executable.md
  - name: submit
    glob: architecture/roadmap/tickets/030-submitting-a-review-report.md
  - name: refusing
    glob: architecture/roadmap/tickets/042-refusing-an-unsubmitted-review-report.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
rework: 0
attempts: 0
blockers: []
order: 37.75
---
Build items 8-10 of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md): at-task review submit takes the Review Report's --revision (required) and refuses a report whose reviews Pin differs from the Task's revision (exit 4, listing the History entries in between) or that has none (exit 5); at-review create stamps the Task's revision; at-review submit checks the Pin before it moves the report out of draft and passes the report's revision on. Outline: to be detailed with 'Detail' before work starts.

## History

- 2026-11-24T13:56:42.240507900Z agent:meta — created
- 2026-11-24T13:57:02.124191600Z agent:meta — moved after T-0051
