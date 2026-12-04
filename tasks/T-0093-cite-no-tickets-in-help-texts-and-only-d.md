---
id: T-01M906QK92ZPKWFFVRP2N424P0
handle: T-0093
type: task
title: Cite no tickets in help texts and only decision tickets in javadoc
status: draft
revision: 1
created: 2026-12-04T09:38:56.445225300Z
updated: 2026-12-04T09:38:56.445225300Z
author: agent:meta
refs:
  - id: T-01M906QEQKSKN4EW5GW1Y2A03Y
    rel: depends-on
    handle: T-0092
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
  - name: review-p3
    glob: architecture/roadmap/reviews/phase-3-review.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: tools/wayfinder/src/main/resources/openapi.yaml
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Apply [Tools first: renumbering the phases after P3](roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md) item 6 (input `decision`; P3 review finding 23, input `review-p3`): the contracts of all Tools cite no tickets (today `roadmap`, `wayfinder` and `task` do); javadoc cites decision tickets only, never a Detail ticket (`at-roadmap list --type ticket --filter 'kind = detail'` lists them; `grep -rn TICKET- tools/` finds the citations). Reword each help text so it states the behaviour without the citation; change no behaviour.

Tests: a test in `common` or each Tool that fails when a contract's text contains `TICKET-`.

## History

- 2026-12-04T09:38:56.380965100Z r1 agent:meta create content — created
