---
id: T-01MB5Y9M69Y4DE79P5GGX5E9FY
handle: T-0169
type: task
title: Fix the code findings of the P7 review
status: draft
revision: 1
created: 2026-12-31T11:38:20.237771478Z
updated: 2026-12-31T11:38:20.237771478Z
author: agent:meta
refs:
  - id: T-01MB46VARQEM8XFZYMB6MPNR62
    rel: depends-on
    handle: T-0167
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-7-review.md
  - name: reports
    glob: docs/review-report/REVIEW-{0154,0156,0159,0160,0161,0163,0164,0165,0166}-*.md
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: t0197
    glob: roadmap/ticket/TICKET-0197-*.md
  - name: decided
    glob: roadmap/ticket/TICKET-{0201,0202,0203,0204,0205,0206}-*.md
outputs:
  - path: tools/prompt-runner/src/main/java/com/gft/tsbo/agenttools/promptrunner/domain/HumanSteps.java
  - path: tools/prompt-runner/src/main/java/com/gft/tsbo/agenttools/promptrunner/usecase/RunLoop.java
rework: 0
attempts: 0
blockers: []
---
Fix findings 4 to 8 of the P7 review (input `review`), test-first, as their Decision lines settle; the Review Reports they cite (input `reports`) have the details. T-0168 closes P7 and waits for this Task.

1. **Finding 4, the Stop Summary**: after a stop with the cause `repeated` or `refused`, the printed command names the step's own Task or ticket, so that it shows the right one after `loop --group` too; at the usage limit in Parallel Mode every Run aborted for another reason gets its own step.
2. **Finding 5, three failures of the loop**: an `Error` on the calling thread ends the active Agents and releases their Tasks; an unexpected exception of `next` in `RunLoop.blockers` keeps the Runs, the totals and the Stop Summary; Ctrl-C before the loop has begun ends without an internal error.
3. **Finding 6, the approval by the loop**: the loop adds a line to the Task's History that it gave the approval; the author stays the caller.
4. **Finding 7, tests for four rules**: the exit code 130 of the process itself after SIGINT; `loop --group` with only claimed tickets left (exit 14); a Quality check of a Task without outputs beside other Runs; the order of `at-task ready` with `--format fields:`.
5. **Finding 8, style**: `TaskHistory.LINKED` and the messages of `Transitions.submitReview` cannot drift apart unnoticed; the overlong lines in `StopReason`, `FakeTaskModule` and the contract of `at-task` are wrapped, and, from REVIEW-0166 finding 1, those in the contract of `at-prompt-runner`.

Out of scope: findings 9 to 14, which T-0168 carries out, and the accepted ones. If the human's `mvn verify` on Windows (finding 2) has reported failures by then, its failures are recorded in this Task's History and belong to its scope.

Tests: each fix of 1 to 3 has a test that fails before it; the tests of 4; the existing tests of the loop stay green, with and without `--parallel`. New tests that send signals are disabled on Windows, as the existing ones are.

## History

- 2026-12-31T11:38:20.189065169Z r1 agent:meta create content — created
