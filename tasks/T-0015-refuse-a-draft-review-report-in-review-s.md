---
id: T-01M78BK2PT177AQ4FAF196WYGE
handle: T-0015
type: task
title: Refuse a draft Review Report in review submit
status: done
revision: 11
created: 2026-11-12T17:06:23.066309800Z
updated: 2026-11-17T10:54:35.391967300Z
author: agent:meta
refs:
  - rel: depends-on
    id: T-01M75EDBXVBS4069041CR026AX
  - rel: depends-on
    id: T-01M75EDCE4NE9V01FH8R9DRF5S
group: p2
role: coder
template: work-on-task
review: human
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers:
  - id: B1
    question: 'Ticket 042 item 4 says the refusal''s problem carries ''status'' (the
      Report''s status). But ''status'' is the RFC 9457 member of every Problem (required
      integer, the HTTP status code), and Problem.with(''status'', ''draft'') overwrites
      it, so the refusal no longer matches the Problem schema. Recommendation: name
      the field ''report-status'' (amend ticket 042 by a new ticket or a note). Alternatives:
      drop the field (the detail names the status), or keep ''status'' as decided.'
    raised-by: agent:coder
    raised: 2026-11-17T10:35:22.120036200Z
    answer: 'Drop the field: the refusal carries no extra field (No status field in
      the review submit refusal).'
    resolved-by: human:Thomas Brunko
    resolved: 2026-11-17T10:45:44.118752400Z
order: 6.5
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/030-submitting-a-review-report.md
  - name: amendment
    glob: architecture/roadmap/tickets/042-refusing-an-unsubmitted-review-report.md
  - name: doc-reads
    glob: architecture/roadmap/tickets/035-handing-document-reads-to-at-doc.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: tools-guide
    glob: tools/CLAUDE.md
---
at-task review submit links a Review Report only when it has been submitted: its status must be review or approved. A Review Report in draft or superseded is refused with exit 5, for both verdicts, and the Task and the Report stay unchanged. The decisions are in 'Submitting a Review Report' (input decision) as amended by 'Refusing an unsubmitted Review Report' (input amendment); read both first.

Scope:

- Transitions.submitReview in tools/task: after the existing checks (the Task is in-review, the Report exists, is a review-report and has a 'reviews' reference to the Task) and before the verdict is read, check the Report's status. Take it from the entry the port Documents already returns (Documents.Item.status, from the invocation's one at-doc find); add no show call and change neither the port nor its adapter AtDocDocuments. at-task never writes the Review Report.
- A draft is refused with Problem.rejected and a message naming the real Handle and revision, in the form 'REVIEW-0003 is a draft; submit it first: at-doc submit REVIEW-0003 --revision 2'. A superseded Report is refused with a message saying its verdict has been replaced and its successor is to be linked instead. Neither problem carries an extra field; its status stays the RFC 9457 code ('No status field in the review submit refusal').
- The description of review.submit in tools/task/src/main/resources/openapi.yaml names the precondition: the Report must be in review or approved; the reviewer runs at-doc submit first.

Tests, test-first, in TaskCliTest through CliHarness with the real at-doc (doc is already a test dependency of tools/task):

- Create the Review Report with at-doc create (type review-report, a 'reviews' ref to the Task, a verdict), so it starts as a draft. review submit exits 5 for verdict approved and for verdict changes-requested; the Task stays in-review with its revision unchanged, and the Report stays a draft at its revision. The message names at-doc submit with the Report's Handle and revision.
- After at-doc submit the same review submit succeeds (approved: done; changes-requested: open with rework 1). A Report approved with at-doc approve without a submit is accepted too.
- A superseded Report (at-doc supersede, then approving the successor) is refused with exit 5; linking the successor succeeds.
- A draft of the wrong type or without a 'reviews' reference to the Task is refused for that, not for its status.
- Check the --format md output of the refusal and keep it in a test.

The existing fixtures (the review helper in TaskCliTest) write Reports as approved and stay green unchanged. REVIEW-0012 in the repo's docs/ is the human's to approve; do not touch it.

## History

- 2026-11-12T17:06:23.058517300Z agent:meta — created
- 2026-11-12T17:06:40.083941800Z agent:meta — moved after T-0006
- 2026-11-17T09:25:32.006279400Z agent:meta — updated outputs
- 2026-11-17T10:24:51.148221600Z agent:meta — updated description, inputs, outputs
- 2026-11-17T10:32:07.506629700Z agent:coder [open → in-progress] — started
- 2026-11-17T10:35:20.918295100Z agent:coder — Tests first in TaskCliTest.ReviewSubmit through the real at-doc; Transitions.submitReview refuses draft and superseded Reports after the type and reviews checks; review.submit's description names the precondition; mvn verify green.
- 2026-11-17T10:35:22.120036200Z agent:coder [in-progress → open] — blocker raised: Ticket 042 item 4 says the refusal's problem carries 'status' (the Report's status). But 'status' is the RFC 9457 member of every Problem (required integer, the HTTP status code), and Problem.with('status', 'draft') overwrites it, so the refusal no longer matches the Problem schema. Recommendation: name the field 'report-status' (amend ticket 042 by a new ticket or a note). Alternatives: drop the field (the detail names the status), or keep 'status' as decided.
- 2026-11-17T10:45:44.118752400Z human:Thomas Brunko — blocker B1 resolved: Drop the field: the refusal carries no extra field (No status field in the review submit refusal).
- 2026-11-17T10:45:52.129142500Z agent:coder [open → in-progress] — started
- 2026-11-17T10:45:53.231914900Z agent:coder — B1 answered: the refusal carries no extra field (ticket 043); the tests check that the problem's status stays the integer code; mvn verify green; md refusal checked by hand.
- 2026-11-17T10:45:54.927401800Z agent:coder [in-progress → in-review] — finished: review submit refuses a draft or superseded Review Report (exit 5) after the type and reviews checks, naming at-doc submit with the real Handle and revision; beyond the contract, look at Transitions.checkSubmitted, the ReviewSubmit tests in TaskCliTest, the new ticket 043 with its notes in 042 and the map, and the Task description's stale line 'Both problems carry the field status', superseded by 043.; waiting for review
- 2026-11-17T10:52:56.283964400Z human:tsbo [in-review → done] — approved in REVIEW-0014
- 2026-11-17T10:54:35.391967300Z agent:meta — updated description
