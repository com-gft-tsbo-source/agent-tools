---
id: T-01M906QK92ZPKWFFVRP2N424P0
handle: T-0093
type: task
title: Cite no tickets in help texts and only decision tickets in javadoc
status: done
revision: 9
created: 2026-12-04T09:38:56.445225300Z
updated: 2026-12-09T13:30:20.430732200Z
author: agent:meta
refs:
  - id: T-01M906QEQKSKN4EW5GW1Y2A03Y
    rel: depends-on
    handle: T-0092
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M906GFE3NZGBP5YR2H7QBKSP
    rel: input
    handle: TICKET-0138
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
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
attempts: 1
blockers: []
preflight-validation:
  revision: 3
  policy: v1
---
Apply [Tools first: renumbering the phases after P3](roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md) item 6 (input `decision`; P3 review finding 23, input `review-p3`): the contracts of all Tools cite no tickets (today `roadmap`, `wayfinder` and `task` do); javadoc cites decision tickets only, never a Detail ticket (`at-roadmap list --type ticket --filter 'kind = detail'` lists them; `grep -rn TICKET- tools/` finds the citations). Reword each help text so it states the behaviour without the citation; change no behaviour.

Tests: a test in `common` or each Tool that fails when a contract's text contains `TICKET-`.

## History

- 2026-12-04T09:38:56.380965100Z r1 agent:meta create content — created
- 2026-12-04T21:50:42.539245788Z r2 human:brunko [draft → in-progress] start lifecycle — started
- 2026-12-04T21:59:05.956938860Z agent:coder log lifecycle — Decisions: literal TICKET- test over all contracts (in common); only kind=detail citations removed from javadoc; no javadoc test; tools/CLAUDE.md left; outputs unchanged. Contracts reworded, 24 java files' javadoc edited, mvn verify green.
- 2026-12-04T21:59:09.275957337Z r3 agent:coder [in-progress → open] finish lifecycle — finished the Preflight: Reworded the roadmap, wayfinder and task contracts to cite no tickets, removed Detail-ticket citations from javadoc, added ContractsCiteNoTicketsTest in common; mvn verify green.
- 2026-12-04T21:59:15.848866102Z r4 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T21:59:17.175654244Z agent:coder log lifecycle — Execute: the work was done during the Preflight session; mvn verify green
- 2026-12-04T21:59:19.933518695Z r5 agent:coder [in-progress → open] fail lifecycle — failed run: The output tools/roadmap/src/main/resources/openapi.yaml has not changed since the Task's first start. The output tools/wayfinder/src/main/resources/openapi.yaml has not changed since the Task's first start. The output tools/task/src/main/resources/openapi.yaml has not changed since the Task's first start.
- 2026-12-04T22:01:02.054837398Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T22:05:02.904991556Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Contracts of roadmap, wayfinder and task cite no tickets; Detail-ticket citations removed from javadoc; ContractsCiteNoTicketsTest in common. Reviewer: look at the javadoc edits in 24 files, and tools/CLAUDE.md, which still links Detail tickets.; waiting for review
- 2026-12-04T22:13:06.094235978Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0091
- 2026-12-09T13:30:20.430732200Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
