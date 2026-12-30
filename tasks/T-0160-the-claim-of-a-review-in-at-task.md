---
id: T-01MB46TENR1714AQ7XKE6BTCH1
handle: T-0160
type: task
title: The claim of a review in at-task
status: draft
revision: 1
created: 2026-12-30T19:28:51.388642879Z
updated: 2026-12-30T19:28:51.388642879Z
author: agent:meta
refs:
  - id: T-01MB46TB35PSCQ20EKQKB6T90A
    rel: depends-on
    handle: T-0159
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: t0184
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: t0190
    glob: roadmap/ticket/TICKET-0190-*.md
  - name: t0013
    glob: roadmap/ticket/TICKET-0013-*.md
  - name: t0053
    glob: roadmap/ticket/TICKET-0053-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build the part of [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) item 3 (input `t0197`) that belongs to `at-task`, on the Agent's review of [TICKET-0184](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) item 7 and [TICKET-0190](roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md): a Run claims the review of an `in-review` Task an Agent may review; the Run and a Lease are recorded while the status stays `in-review`. `review submit` and `blocker add` end the Run; `release` as `failed` counts an attempt and above the limit raises a Blocker, as `aborted` it counts none; an expired Lease is released as [TICKET-0013](roadmap/ticket/TICKET-0013-recovering-from-aborted-runs.md) item 4 says. While the claim is held, nobody else gets the review from `next`, and a Task under review counts as running for the overlap of outputs (item 13).

The name and form of the command are settled in the Preflight. A review in a session, without a claim, works as before.

Tests: a second claim is a conflict; every end of the Run; the expired Lease; `next` and `next --group` while a review is claimed; a Ready Task whose outputs overlap waits.

## History

- 2026-12-30T19:28:51.312880789Z r1 agent:meta create content — created
