---
id: T-01M906PZSA1QBF80ADPMESMTN8
handle: T-0089
type: task
title: Give at-task lint counts and name glob waits as such
status: draft
revision: 1
created: 2026-12-04T09:38:36.489809800Z
updated: 2026-12-04T09:38:36.489809800Z
author: agent:meta
refs:
  - id: T-01M906PR3001WTR4YHVZD1WZ6G
    rel: depends-on
    handle: T-0088
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: review-p2b
    glob: architecture/roadmap/reviews/phase-2b-review.md
  - name: review-p3
    glob: architecture/roadmap/reviews/phase-3-review.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Two deferred review findings of `at-task`:

1. P2b review finding 9 (input `review-p2b`): `at-task lint` returns a `LintReport` with counts (documents, errors, warnings, infos, issues), as `at-doc lint` and `at-roadmap lint` do; the exit codes stay.
2. P3 review finding 18 (input `review-p3`): `next` and `start` give a Task that waits on a ticket through an input glob the reason `input <name> matches TICKET-NNNN (<status>)`, not `awaits TICKET-NNNN`; the entry in `waiting-for-human` keeps its kind `awaits`.

Tests: lint's counts on a scratch Workspace with one error and one warning; `next` with one Task awaiting a ticket and one matching it by glob shows both reasons.

## History

- 2026-12-04T09:38:36.429868500Z r1 agent:meta create content — created
