---
id: 046
title: A review Executable
labels: [wayfinder:grilling]
status: closed
assignee: Thomas Brunko
blocked_by: [9, 23, 30]
---

## Question

> Rescheduled by [Query, output and graph enhancements in P2](048-query-output-and-graph-enhancements.md): decided in P2 when T-0025 is detailed, by the human's choice rather than after P3's reviewer Prompt Template.

Should the `doc` Tool get a third Executable `at-review`, like `at-spec`, that serves the reviewer's task?

Today a reviewer works across two Executables: `at-doc create --type review-report` and `at-doc submit` for the Review Report, then `at-task review submit` to link it and decide done or rework ([Submitting a Review Report](030-submitting-a-review-report.md)). By the principle of [Spec/ADR tool and document store](023-spec-adr-tool-and-document-store.md) (item 1), an Executable is named after the task it serves, offers only what that task needs and keeps its context consistent.

Points to settle:

- **Which types it owns**: `review-report` only, or also `finding`. Findings are written by any Run (`finish` approves them) and by analysts in P3, not only by reviewers, so they may have to stay with `at-doc`.
- **Crossing Tools**: `review submit` changes a Task's state and belongs to `at-task`. Does `at-review submit` call it in-process ([ADR 0006](../../../docs/adr/ADR-0006-tools-call-each-other-in-process-through.md)) so the reviewer needs one Executable, or do the two steps stay separate?
- **Checks it could enforce**: one Review Report per reviewed Task and review, a verdict consistent with the severities of its Findings.
- **Whether it pays off**: the reviewer's own write commands are few, and reading stays store-wide in `at-doc`. Decide with the P3 Prompt Template `reviewer/review-document` ([Prompt inventory](009-prompt-inventory.md)), when its Prompt shows whether two Executables are a real burden.

## Resolution

Resolved by [The review Executable](053-the-review-executable.md) while detailing T-0025: yes, `at-review` is built in P2. It writes `review-report` only, and its `submit` submits the Review Report and calls `at-task review submit` in-process. It enforces one open Review Report per Task under review and exactly one `reviews` ref. The severity check waits for P3.
