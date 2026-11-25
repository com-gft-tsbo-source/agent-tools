---
id: T-01M875YS7ES9ES2A2RFQC99EZN
handle: T-0055
type: task
title: Print requested reports in the requested format
status: open
revision: 3
created: 2026-11-24T16:24:22.542140900Z
updated: 2026-11-24T16:24:46.155645000Z
author: agent:meta
refs: []
group: p2b
role: coder
template: work-on-task
review: human
vars:
  kind: creation
  phase: P2b
  project: agent-tools
rework: 0
attempts: 0
blockers: []
order: 37.96875
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md
  - name: checking
    glob: architecture/roadmap/tickets/029-checking-documents.md
  - name: cli
    glob: architecture/roadmap/tickets/005-cli-conventions.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
---
Build [Errors as JSON, reports in the requested format](architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md): errors stay problem details, JSON on stderr in every format; lint and validate (at-doc, at-spec, at-review, at-task, at-template) print their issues as the response in the requested format, also with exit 5; common gets a result carrying a body with a non-zero exit; in-process callers such as at-task finish reading at-doc lint follow. Outline: to be detailed with 'Detail' before work starts.

## History

- 2026-11-24T16:24:22.509879800Z agent:meta — created
- 2026-11-24T16:24:43.776113100Z agent:meta — moved after T-0054
- 2026-11-24T16:24:46.155645000Z agent:meta — updated inputs
