---
id: T-01M906QEQKSKN4EW5GW1Y2A03Y
handle: T-0092
type: task
title: Add a --reopen-to flag to review submit and at-review create
status: draft
revision: 1
created: 2026-12-04T09:38:51.786256400Z
updated: 2026-12-04T09:38:51.786256400Z
author: agent:meta
refs:
  - id: T-01M906Q73DDHANT4KRBYER2YB7
    rel: depends-on
    handle: T-0091
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: review-p3
    glob: architecture/roadmap/reviews/phase-3-review.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/doc/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
P3 review finding 6 (input `review-p3`): `at-task review submit` and `at-review create` get a flag `--reopen-to <draft|open>` beside the field `reopen-to` of the Review Report ([Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) item 5, input `drafts`); the default stays `open`; the flag fills the field, and with verdict `approved` it is refused (exit 5).

Tests: both commands with `--reopen-to draft` send the Task to `draft`; the default; the refusal; the test `TaskCliTest$ReviewSubmit#reopenToOpenIsTheDefault` no longer sets the field (P3 review finding 24).

## History

- 2026-12-04T09:38:51.732120300Z r1 agent:meta create content — created
