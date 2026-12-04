---
id: T-01M906PR3001WTR4YHVZD1WZ6G
handle: T-0088
type: task
title: Skip hand-edited tickets when releasing expired Leases
status: draft
revision: 1
created: 2026-12-04T09:38:28.594777200Z
updated: 2026-12-04T09:38:28.594777200Z
author: agent:meta
refs:
  - id: T-01M906PHD8PNWSZ7PP9SZK1A1N
    rel: depends-on
    handle: T-0087
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0138-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0119-*.md
  - name: release-rule
    glob: roadmap/ticket/TICKET-0110-*.md
  - name: review-p2b
    glob: architecture/roadmap/reviews/phase-2b-review.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: docs/agents/issue-tracker.md
  - path: architecture/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Build [Releasing an expired Lease over a hand edit](roadmap/ticket/TICKET-0119-releasing-an-expired-lease-over-a-hand-e.md) (input `ticket`): the automatic release of expired Leases in `frontier`, `next`, `claim` and `recover` skips a ticket whose Tool fields were edited by hand, leaves its Lease, and reports it under `skipped` with the reason; `at-roadmap lint` reports it; only an explicit `release` frees it (`Claims.releaseExpired()` today calls `releaseNow` without `refuseToolFieldEdits`).

With it, finding 7 of the P2b review (input `review-p2b`): `at-roadmap lint` names `reindex` when a file's revision is below the index's record, and the tracker doc and `architecture/CLAUDE.md` say: after switching branches, run `at-roadmap reindex`.

Tests: a scratch Workspace with a claimed ticket whose Lease expired and whose Tool fields were edited by hand; each of the four commands leaves it claimed and reports it; `release` after the fix frees it; the lint message names `reindex`.

## History

- 2026-12-04T09:38:28.546206500Z r1 agent:meta create content — created
