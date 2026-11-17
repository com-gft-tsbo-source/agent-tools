---
id: REVIEW-01M7MF5QJN8ZQN2AE9SJWW6X3Y
handle: REVIEW-0012
type: review-report
title: 'Review of T-0006: hand over at-task''s Document reads to at-doc'
status: approved
revision: 2
created: 2026-11-17T09:59:53.173633100Z
updated: 2026-11-17T10:28:39.777079800Z
author: human:Thomas Brunko
refs:
  - id: T-0006
    rel: reviews
verdict: approved
approved:
  by: human:tsbo
  at: 2026-11-17T10:28:39.777079800Z
  revision: 2
---
# Review of T-0006: hand over at-task's Document reads to at-doc

## Summary

T-0006 is done as decided in [Handing at-task's Document reads to at-doc](../../architecture/roadmap/tickets/035-handing-document-reads-to-at-doc.md), its amendments and [ADR 0006](../../architecture/adr/0006-tools-call-each-other-through-their-contract.md). `at-task` reads, lints and approves Documents only through the port `Documents`, which calls `at-doc` in-process through its contract. The rework requested in REVIEW-0011 replaced the child process. `mvn verify` is green, and the at-task tests are back to a few seconds.

## Findings

- `InvocationContext.call`, `LocalCalls` and `RequestCheck` in `tools/common` give every Tool the same way to call another one; `tools/CLAUDE.md` describes it.
- The layered `vars`, the checks in `finish` (expected kind, lint, approval, Task last) and the `enriched` revisions behave as ticket 039 decided.
- The rework Run could finish only after T-0018 changed the output rules; its outputs now name the files a follow-up relies on.
- Not done, as agreed: a Failed Run keeps `run`, so a later `start` without `--run` writes its snapshot under a stale key. It needs its own Task.

## Requested changes

None.
