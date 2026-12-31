---
id: REVIEW-01MB6036YXE0ZNC9HZ54W73PWM
handle: REVIEW-0167
type: review-report
title: Review of T-0169
status: review
revision: 3
content-revision: 2
created: 2026-12-31T12:09:47.233589120Z
updated: 2026-12-31T12:10:08.081286549Z
author: agent:reviewer
refs:
  - id: T-01MB5Y9M69Y4DE79P5GGX5E9FY
    rel: reviews
    handle: T-0169
    revision: 7
verdict: changes-requested
submitted:
  by: agent:reviewer
  at: 2026-12-31T12:10:08.081011716Z
  revision: 3
---
# Review of T-0169

## Summary

Checked: the whole uncommitted change against the description, C1 to C7, the P7 review (findings 4 to 8), TICKET-0197 and TICKET-0202; `Cli.stream`, `RunLoop`, `ShutdownInterruption`, `JdkProcessLauncher`, `RunTask` and `RunTicket` line by line.

- Full `mvn verify`: green, 2581 tests, 0 failures, 0 errors, 1 skipped (Windows only), 4:53 min. `at-template lint --dir prompts` and `at-task lint`: clean.
- Finding 4 in a scratch Workspace: `loop --group p2` with a review Prompt that does not render stopped with `refused`, exit 10, `task: T-0002`; the printed `at-task show T-0002 --format md` runs and shows that Task.
- SIGTERM at ten instants each (0.25 to 3 s) of `loop` and `run --task`: no internal error, the Task always back in `open` at 0 attempts.
- The contracts, compared as parsed YAML with HEAD: that of `at-task` differs in line breaks only, that of `at-prompt-runner` in line breaks and the additions the Task asks for. No line is above 120 characters.
- The fixes taken out in a copy, to see their tests fail: all did but one (finding 2 below).

Verdict: the product code settles findings 4 to 8, but tests have to change: one of this Task and three older ones of P7 cannot pass on Windows, where the human runs the build next, and the test of the main fix of finding 5 passes without that fix.

## Findings

1. **error: Agent scripts in `LoopTest` that do not survive Windows** (`assembly/src/test/java/com/gft/tsbo/agenttools/assembly/LoopTest.java`). Derived from the code and the documented quoting, not run on Windows.
   - Lines 76-77 (new, `anApprovalStandsWhenItsLineCannotBeWritten`), and lines 42-43 and 237-238 (from T-0162): the stub runs `at-task refine … --body` with inline JSON. `StubAgent` starts `at-task.cmd` with `ProcessBuilder`, and Java on Windows does not escape quotes inside an argument (javadoc of `ShellFinder`, "Environment gotchas" in CLAUDE.md). `WindowsArguments.split` makes `{description: Build`, `it`, `well.}` of it, and `refine` ends with exit 2. With exactly these arguments in a scratch Workspace the Preflight went straight to `open`, without an approval: no event `approved`, no line of the loop, no `awaiting-approval`, which the three tests assert. `RunTaskTest` passes `@finding.json` for this reason.
   - Line 447 (from T-0164, `theSecondStopReplacesTheSummaryOfTheFirst`): the question `Which\n# one?` goes through `at-task.cmd` too. `cmd.exe` ends a command line at a line break, so the Blocker cannot get the text line 453 expects.
2. **error: the test of the `Error` does not test that the Runs are ended** (`ParallelLoopTest#anErrorOfTheJvmEndsTheActiveRunsAndIsReportedWithThem`). Without `interruption.request()` in `RunLoop.broken` it still passes, after 20 s: `await("request")` then fails inside the Runs, and the loop reports such a Run as `aborted` too. The Task asks for a test of each fix that fails without it, and this is the fix of C3.
3. **note**: an `Error` between `records.reserve()` and `hold` (`RunTask.stage`, `RunTicket.run`) leaves the empty directory of the Run, and an `Error` thrown by `tasks.start` after its write leaves the Task to its Lease. Very narrow; nothing to do.
4. **note**: a `loop` that a signal reaches before `endsWhenInterrupted` ends with `stopped` and `data: null`, without a Stop Summary. This follows C4 and `tools/CLAUDE.md`; nothing was started then.

## Requested changes

1. In `LoopTest`, lines 42-43, 76-77 and 237-238: pass no quotes on the command line of the Agent's command, e.g. `"--description", "Build it well."` in place of `"--body", "{…}"`.
2. In `LoopTest`, line 447: get the question with its line break to `at-task` without `at-task.cmd`, e.g. from a script file run with `Bash.required()`, as `LoopParallelTest` runs its Agent. The assertion on `Which # one?` stays.
3. In `ParallelLoopTest#anErrorOfTheJvmEndsTheActiveRunsAndIsReportedWithThem`: assert that the Runs were asked to end, e.g. that `log` contains `request` or that the `reason` of both Runs is `interrupted`, and see it fail without `interruption.request()`.

## History

- 2026-12-31T12:09:47.173335256Z r1 agent:reviewer create content — created
- 2026-12-31T12:10:03.801525289Z r2 agent:reviewer revise content — revised
- 2026-12-31T12:10:08.081286549Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
