---
id: T-01M77VXD4WW8HTEK1DM7NRTC4E
handle: T-0012
type: task
title: Request a review of a done Task in at-task
status: done
revision: 5
created: 2026-11-12T12:32:24.244037500Z
updated: 2026-11-12T12:59:57.252073400Z
author: agent:meta
refs: []
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - glob: tools/task/**
rework: 0
attempts: 0
blockers: []
order: 1.5
---
Implement 'Reviewing a done Task' (architecture/roadmap/tickets/028-reviewing-a-done-task.md): the human command at-task review request <task> --revision n --review <human|agent|agent+human> [--reason]. It puts a done Task, or an open Task whose last Run failed only its output checks, in-review without a Run and without output checks, records the review kind and a History entry, and refuses any other state (exit 5). Verdicts through review submit as after any review. Afterwards put T-0002 in review with it.

## History

- 2026-11-12T12:32:24.214379800Z agent:meta — created
- 2026-11-12T12:32:31.273783700Z agent:meta — moved before T-0002
- 2026-11-12T12:49:46.516394400Z agent:coder — started
- 2026-11-12T12:52:16.065315100Z agent:coder — finished: at-task review request (ticket 028): done Task, or open one whose last Run failed only its output checks, goes in-review without a Run; review kind recorded; History.lastRunFailed in domain; TaskCliTest.ReviewRequest and HistoryTest. mvn verify green.; waiting for review
- 2026-11-12T12:59:57.252073400Z human:Thomas Brunko — approved in REVIEW-0004
