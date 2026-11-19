---
id: T-01M75EDAEBMPR34DPKV7KMWMKQ
handle: T-0002
type: task
title: 'Build at-doc: store, index, list, find and show'
status: done
revision: 15
created: 2026-11-11T13:57:56.827797600Z
updated: 2026-11-12T12:59:56.720389400Z
author: agent:meta
refs:
  - id: T-01M75ED9XBCKMG3J9JD04A61S3
    rel: depends-on
  - id: T-01M77VXD4WW8HTEK1DM7NRTC4E
    rel: depends-on
group: p2
role: coder
rework: 0
attempts: 1
blockers: []
template: work-on-task
outputs:
  - glob: tools/doc/**
  - glob: tools/common/**
review: human
---
The doc Tool with its two Executables at-doc and at-spec (ADR 0005, tag-selected); the store over docs/<type>/ with an index holding the full frontmatter, refreshed incrementally; reindex; at-doc list and the Agent Commands find and show across all Documents as decided in 'Document queries'; at-spec show and list for spec/adr. See architecture/roadmap/phase-2-specs-and-documents.md and 'Spec/ADR tool and document store'. Add --format jsonl to the dispatcher; at-task list then emits one Task per line with its group ('Managing Groups' item 7).

## History

- 2026-11-11T13:57:56.807410100Z agent:meta — created
- 2026-11-12T09:19:55.117286400Z agent:meta — updated description
- 2026-11-12T10:15:24.546002300Z agent:meta — updated description
- 2026-11-12T11:27:06.662574500Z agent:meta — updated template
- 2026-11-12T11:28:09.714274200Z agent:meta — updated outputs
- 2026-11-12T11:28:39.462617600Z agent:meta — updated outputs
- 2026-11-12T11:34:52.990500600Z agent:coder — started
- 2026-11-12T11:52:40.978144500Z agent:coder — Ticket 'Commands per Executable and multi-line fields' (026) settled with the human: operationId led by the Executable name drops that word (spec.list -> at-spec list); multi-line fields get their own md heading.
- 2026-11-12T12:05:09.331500700Z agent:coder — Built: doc Tool (at-doc find/show/list/reindex, at-spec list/show), incremental index refresh (size+mtime), --format jsonl in the dispatcher (at-task list one Task per line), multi-line md fields, command words per Executable. mvn verify green; md output of every new command checked.
- 2026-11-12T12:05:10.125776Z agent:coder — finished: doc Tool with at-doc (find, show, list, reindex) and at-spec (list, show) over docs/<type>/ and an incrementally refreshed index; --format jsonl; ticket 026 (commands per Executable, multi-line md fields). Not committed: awaiting human review.
- 2026-11-12T12:18:37.138334500Z agent:coder — Review rework: ticket 027 'Limiting list output' (all unless --limit; --offset only with --limit, skips m). Applied to at-doc find/list, at-spec list, at-task list and group list via common Page / OperationRequest.page(); principle in VISION.md. mvn verify green.
- 2026-11-12T12:24:42.323237800Z agent:coder — reopened: redo T-0002
- 2026-11-12T12:24:47.619576900Z agent:coder — updated review
- 2026-11-12T12:24:57.260023400Z agent:coder — started
- 2026-11-12T12:24:58.023660500Z agent:coder — failed run: No file matching tools/doc/** changed since the Run started. No file matching tools/common/** changed since the Run started.
- 2026-11-12T12:32:30.775827900Z agent:meta — updated depends-on
- 2026-11-12T12:52:17.018603300Z agent:coder — review requested (human): Work of 2026-11-12 (PR #13) awaits the human's review; finish could not reach in-review after redo.
- 2026-11-12T12:59:56.720389400Z human:Thomas Brunko — approved in REVIEW-0003
