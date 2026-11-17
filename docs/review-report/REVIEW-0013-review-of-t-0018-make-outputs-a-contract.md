---
id: REVIEW-01M7MF6XS3GT5BGBXQDT6QPRPK
handle: REVIEW-0013
type: review-report
title: 'Review of T-0018: make outputs a contract of named files'
status: approved
revision: 2
created: 2026-11-17T10:00:32.291554100Z
updated: 2026-11-17T10:11:46.041872900Z
author: human:Thomas Brunko
refs:
  - id: T-0018
    rel: reviews
verdict: approved
approved:
  by: human:Thomas Brunko
  at: 2026-11-17T10:11:46.041872900Z
  revision: 2
---
# Review of T-0018: make outputs a contract of named files

## Summary

T-0018 is done as decided in [Outputs as a contract](../../architecture/roadmap/tickets/041-outputs-as-a-contract.md). Outputs name files by `path`, Documents or `enrich` targets, and globs are refused. `finish` checks that each output was produced since the Task's first start until its first successful `finish`, and afterwards only that it exists. Transitions mark their state change in the History. `mvn verify` is green, and T-0006 finished its rework Run under these rules.

## Findings

- `domain.Outputs`, `domain.Overlap` and `domain.History.changes` hold the rules; `TaskListContext.edited` writes the markers for every status change, so no transition can forget one.
- A `log` line cannot fake a finish, and the tests show it.
- Lines without a marker count by their text only before a Task's first marked line. That rule is transitional and removed by T-0019.
- T-0018's own Run was released as aborted to convert its outputs; that cost no attempt, and its first start stays in the History.
- The tests that need a first start before the current one edit the History's timestamp, because the harness clock is fixed. That is acceptable for now.

## Requested changes

None.
