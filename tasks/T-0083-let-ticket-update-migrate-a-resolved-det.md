---
id: T-01M8XYZRG31MHVVDAPC38FWT34
handle: T-0083
type: task
title: Let ticket update migrate a resolved Detailing ticket to detail
status: draft
revision: 1
created: 2026-12-03T12:45:06.454714800Z
updated: 2026-12-03T12:45:06.454714800Z
author: human:tsbo
refs:
  - id: T-01M8S4EHEAHHVYXX662WJ4597S
    rel: depends-on
    handle: T-0075
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: uninterrupted
    glob: roadmap/ticket/TICKET-0116-*.md
  - name: detailing-kind
    glob: roadmap/ticket/TICKET-0126-*.md
stage: preflight
rework: 0
attempts: 0
blockers: []
---
Build in at-roadmap the one change T-0076 needs to migrate the Detailing tickets, as [An uninterrupted Task List](roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) item 11 allows ("this one migration may change resolved tickets") and [Detailing T-0068](roadmap/ticket/TICKET-0126-detailing-t-0068-the-kind-detail.md) item 2 leaves to T-0076's Preflight:

- `ticket update` accepts `--kind detail` on a resolved ticket of kind `grilling`, only together with `--tasks` (required, checked as `ticket create` checks them) and `--ref` (the refs other than part-of and depends-on, replaced; no `amends` left), and no other flag (exit 5). The Resolution, the gist, `resolved` and the status stay as they are.
- The write is checked against the Detail rules of `ticket create` and `lint` (exit 5, nothing written) and appends one History line of class `content` for `ticket update`.
- Every other change of a resolved, out-of-scope or withdrawn ticket stays refused (exit 5), as does changing a Detail ticket's kind; the openapi.yaml description of `ticket update` says so.

Tests: the migration of a resolved `grilling` ticket with `amends` to `detail` with `tasks` and `details`; the refusals (another flag beside it, a kind other than `grilling` or a target other than `detail`, missing `tasks`, a left-over `amends`, a `details` ref to a Detail ticket); the Resolution unchanged byte for byte.

## History

- 2026-12-03T12:45:06.409382300Z r1 human:tsbo create content — created
