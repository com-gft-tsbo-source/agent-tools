---
id: T-01M7SK4NQKRMNQ088M4F9TGZW7
handle: T-0027
type: task
title: Make the doc Tool's Frontends human-only over a generic at-doc
status: open
revision: 1
created: 2026-11-19T09:45:24.998662900Z
updated: 2026-11-19T09:45:24.998662900Z
author: agent:meta
refs:
  - rel: depends-on
    id: T-01M7MWR38D51HJ8HJSTTEJ3Q77
group: p2
role: coder
template: work-on-task
review: human
vars:
  project: agent-tools
  kind: creation
  phase: P2
rework: 0
attempts: 0
blockers: []
---
Outline, to be detailed. Builds 'Expressive Executables for humans' (ticket 054): at-doc writes every type of the doc store (spec, adr and review-report too); at-spec and at-review become Frontends without Agent Commands that refuse types outside their subset with the new wording; 'one open Review Report per Task' becomes a lint error; at-task review submit names at-doc submit again for a draft; architecture/CLAUDE.md lets Agents write ADRs through at-doc.

## History

- 2026-11-19T09:45:24.979572900Z agent:meta — created
