---
id: REVIEW-01MB4R9YBXY4QQYP92BBV78GA5
handle: REVIEW-0160
type: review-report
title: Review of T-0162
status: review
revision: 3
content-revision: 2
created: 2026-12-31T00:34:24.769885958Z
updated: 2026-12-31T00:34:39.554988607Z
author: agent:reviewer
refs:
  - id: T-01MB46TRPZD24YXAJE1BHCQC9C
    rel: reviews
    handle: T-0162
    revision: 7
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-31T00:34:39.554676792Z
  revision: 3
---
# Review of T-0162

## Summary

Checked the whole uncommitted change against the description, the Clarifications C1 to C6, the working rules of the Group and TICKET-0197, 0201, 0202, 0169, 0005, 0013, 0183 and 0184: the contract, `RunLoop`, the Ctrl-C change of the shared dispatcher, the nested guard, the approval, the stub and the tests.

Tests: full `mvn verify` green (2433 tests, 0 failures, 0 errors, 1 skipped). By hand in scratch Workspaces: a Task through Preflight, approval and failed Runs to its Blocker with `--format md` and a changed `attempts-limit` (exit 10); SIGINT to the whole process group four times and to the JVM alone once (each exit 130, `stopped` last with the aborted Run, 0 attempts, the Task `open` again); an invalid limit (exit 2). `at-task lint` and `at-roadmap lint` are clean.

Verdict: approved; the loop does what the Task asks for, and the findings below are minor.

## Findings

1. **Minor, the md output**: with `--format md` and `text`, `run-ended` and `stopped` print their data as one line of JSON, since `Renderer.event` does so for data that is not flat (`tools/common/.../adapter/cli/Renderer.java:183`). For `run-ended` the empty list `warnings` is already enough. The line of `stopped` repeats every Run and is hard to read. This is the generic form streams had before, and TICKET-0202 fixes the fields, so the Task contradicts nothing; the Stop Summary (T-0164) gives the human the readable text. T-0164 is a good place to look at it again.
2. **Minor, the author of the approval**: when a human starts the loop, the History says `human:<name> … approve — approved`, just as if the human had approved the Task. TICKET-0197 item 2 has the loop approve by itself without an Agent and names no author, and `AtTaskTasks.approve` checks that the approval is an Agent's, so no step of the human's is passed. The line itself does not show that the loop gave it, though; a reason or message in it would.
3. **Minor, a test**: `LoopTest.aSignalEndsTheRunAndIsReportedLast` (`assembly/src/test/java/com/gft/tsbo/agenttools/assembly/LoopTest.java:376`) sends SIGTERM and puts the 130 into the result itself, so no test checks the exit code of the process. `RunLoopTest` checks the one of the stop reason, and SIGINT by hand gave 130.
4. **Note, TICKET-0201**: it only fills a gap. TICKET-0197 item 4 goes on after a failed Run because `at-task` counts the attempts, and says nothing on what nobody counts; the phase file (done when 7) forbids an endless repetition. Its bound for a Task matches the code of `at-task` (attempts start anew after each Stage and each rework, and the instances of a Loop are Tasks of their own), so it cuts no orderly course short. It concerns this Group only.
5. **Note, the course of the Preflight**: C1 to C6 and both tickets were recorded before the Preflight Run was started, as the History shows. The Run then started, refined the Task and finished in order, so nothing in the result depends on it.
6. **Note, the dispatcher**: a streaming operation that does not call `endsWhenInterrupted` behaves as before, and the wait is limited to 60 seconds; operations that do not stream are not touched.
7. **Style**: an overlong line in the javadoc of `StopReason`.

## Requested changes

None.

## History

- 2026-12-31T00:34:24.725934043Z r1 agent:reviewer create content — created
- 2026-12-31T00:34:38.170333880Z r2 agent:reviewer revise content — revised
- 2026-12-31T00:34:39.554988607Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
