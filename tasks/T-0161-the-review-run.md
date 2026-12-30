---
id: T-01MB46TM3WBDR03JQMFW1PN7CB
handle: T-0161
type: task
title: The review Run
status: draft
revision: 1
created: 2026-12-30T19:28:56.961340425Z
updated: 2026-12-30T19:28:56.961340425Z
author: agent:meta
refs:
  - id: T-01MB46TENR1714AQ7XKE6BTCH1
    rel: depends-on
    handle: T-0160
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
  - name: t0155
    glob: roadmap/ticket/TICKET-0155-*.md
  - name: t0165
    glob: roadmap/ticket/TICKET-0165-*.md
outputs:
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: types/run.schema.json
  - path: CONTEXT.md
rework: 0
attempts: 0
blockers: []
---
Build [TICKET-0197](roadmap/ticket/TICKET-0197-the-loop-of-at-prompt-runner.md) item 3 (input `t0197`) in `at-prompt-runner run --task`, on the claim of the Task before this one and the Runs of [TICKET-0155](roadmap/ticket/TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) and [TICKET-0165](roadmap/ticket/TICKET-0165-detailing-the-runs-of-at-prompt-runner.md): an `in-review` Task whose review an Agent may do gets a fresh session with the Prompt `review-task`, as author `agent:reviewer`; the outcome is what the reviewer did (`review submit` finished, `blocker add` blocked), else the Run is released; the Run record has the stage `review`. A Task whose review is the human's is refused as today.

Tests, with the `stub` adapter: an approving and a rejecting review, a Blocker, an end without a verdict up to the Blocker above the limit, a timeout, the record's stage.

## History

- 2026-12-30T19:28:56.848108801Z r1 agent:meta create content — created
