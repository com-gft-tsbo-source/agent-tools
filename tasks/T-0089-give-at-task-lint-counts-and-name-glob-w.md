---
id: T-01M906PZSA1QBF80ADPMESMTN8
handle: T-0089
type: task
title: Give at-task lint counts and name glob waits as such
status: done
revision: 9
created: 2026-12-04T09:38:36.489809800Z
updated: 2026-12-09T13:30:20.354331900Z
author: agent:meta
refs:
  - id: T-01M906PR3001WTR4YHVZD1WZ6G
    rel: depends-on
    handle: T-0088
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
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
  - name: review-p2b
    glob: architecture/roadmap/reviews/phase-2b-review.md
  - name: review-p3
    glob: architecture/roadmap/reviews/phase-3-review.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Two deferred review findings of `at-task`:

1. P2b review finding 9 (input `review-p2b`): `at-task lint` returns the shared `LintReport` (`LintReport.of`) as `at-doc lint` and `at-roadmap lint` do: `{documents, errors, warnings, infos, issues: [{severity, document, message}]}`, the rows keyed `document` instead of today's `handle`, `documents` counting the entries checked (Tasks, Sets, Loops and Groups). The exit codes stay: errors exit 5 with the report. The port record `Documents.Issue` stays.
2. P3 review finding 18 (input `review-p3`): in `next`'s `waiting-for-human`, a Task that waits on a ticket through an input glob gets the reason `input <glob> matches TICKET-NNNN (<status>)`, the wording `start` and `show` already give (`TicketWaits.Wait.reason()`), not `awaits TICKET-NNNN (<status>)`; without the trailing period, like the other reasons in `waiting-for-human`. `start` and `show` stay as they are. The entry in `waiting-for-human` keeps its kind `awaits`.

Tests: lint's counts on a scratch Workspace with one error and one warning; `next` with one Task awaiting a ticket and one matching it by glob shows both reasons.

## History

- 2026-12-04T09:38:36.429868500Z r1 agent:meta create content — created
- 2026-12-04T11:40:55.318870400Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-04T11:46:23.738084600Z r3 agent:coder refine content {description} — refined
- 2026-12-04T11:46:27.261478500Z agent:coder log lifecycle — Preflight Q1 [Task]: a glob wait names the input by its glob, input <glob> matches TICKET-NNNN (<status>), in next as in start and show; start and show stay
- 2026-12-04T11:46:30.259037400Z agent:coder log lifecycle — Preflight Q2 [Task]: next's glob-wait reason has no trailing period, like the other reasons in waiting-for-human
- 2026-12-04T11:46:33.354207100Z agent:coder log lifecycle — Preflight Q3 [Task]: lint returns LintReport.of unchanged, rows keyed document, documents counting the entries checked; errors still exit 5
- 2026-12-04T11:46:42.002229000Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: settled with the human that a glob wait is named by its glob (as start and show already do) without a trailing period in next, and that lint returns LintReport.of unchanged with rows keyed document; description refined.; waiting for approval
- 2026-12-04T11:51:54.302492400Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T11:52:13.189826000Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T12:16:10.931152000Z agent:coder log lifecycle — at-task lint returns LintReport.of (rows keyed document, documents counting entries incl. Groups); contract and tests updated; md checked
- 2026-12-04T12:16:13.970614400Z agent:coder log lifecycle — next's glob wait reason now TicketWaits.Wait.cause(): input <glob> matches TICKET-NNNN (<status>), no period; contract and test added; mvn verify green
- 2026-12-04T12:16:18.354171300Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-task lint now returns the shared LintReport and next names a glob wait by its input glob; beyond openapi.yaml a reviewer should look at ReadModel.lint (documents also counts Groups, so one Task gives 2), the new TicketWaits.Wait.cause() and the changed lint tests in TaskCliTest (rows keyed document, md now a counts table plus an issues section).; waiting for review
- 2026-12-04T12:19:26.563592100Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0087
- 2026-12-09T13:30:20.354331900Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
