---
id: REVIEW-01MB61CJ6EHSG625D0Y214PZJM
handle: REVIEW-0168
type: review-report
title: Review of T-0169
status: review
revision: 3
content-revision: 2
created: 2026-12-31T12:32:22.225848022Z
updated: 2026-12-31T12:32:42.437575190Z
author: agent:reviewer
refs:
  - id: T-01MB5Y9M69Y4DE79P5GGX5E9FY
    rel: reviews
    handle: T-0169
    revision: 10
verdict: changes-requested
submitted:
  by: agent:reviewer
  at: 2026-12-31T12:32:42.437310430Z
  revision: 3
---
# Review of T-0169

## Summary

Second review, after the rework that followed REVIEW-0167. It checked the rework in depth, and that the product code is the one REVIEW-0167 reviewed.

- The product code is unchanged since REVIEW-0167: no file under `src/main`, `prompts/` or `tools/CLAUDE.md` was written after it but `RunLoop.java`, where the line `interruption.request()` was taken out and put back. Compared with the copy the first reviewer had made, it differs only in the lines that reviewer had taken out there.
- Full `mvn verify`: green, 2581 tests, 0 failures, 0 errors, 1 skipped (Windows only). `at-template lint --dir prompts` and `at-task lint`: no issues.
- `ParallelLoopTest` in a copy without `interruption.request()` in `RunLoop.broken`: `anErrorOfTheJvmEndsTheActiveRunsAndIsReportedWithThem` fails after 3 s, as it should.
- The changed tests still assert what they did.

Verdict: the error about the `Error` of the JVM is settled, that about Windows only in part: the way chosen for the question with a line break cannot work there, and the same cause fails most of `LoopParallelTest`.

## Findings

1. **error: the `stub` cannot start `bash` on Windows** (`tools/prompt-runner/src/main/java/com/gft/tsbo/agenttools/promptrunner/adapter/ai/StubAgent.java`, `launcher`; reached from `LoopTest.java:450` and `LoopParallelTest.java:76`). Derived from the code, not run on Windows.
   - There `Bash.required()` gives a full path such as `C:\Program Files\Git\bin\bash.exe` (`ShellFinder.find`, called with Windows' settings, confirms it). `StubAgent.launcher` looks for every command in the installation's `bin/` first, with `Path.of(home, "bin", executable + ".cmd")`. A second drive letter inside a path is an `InvalidPathException` ("Illegal char <:>") on Windows, which nothing catches: the stub's process ends before it starts the command. `LoopFixture` always sets the installation, so the lookup is always made.
   - On Linux `Bash.required()` is the bare `bash`, so no build here shows it, and neither did the worker's simulation of the argument splitting.
   - It fails `LoopTest#theSecondStopReplacesTheSummaryOfTheFirst`, whose fix in this rework takes this way, and every test of `LoopParallelTest` whose Runs use the script of its `agent()` (from T-0166). REVIEW-0167 recommended `LoopParallelTest` as the model and did not see this.
2. **settled**: `--description "Build it well."` in the three tests of `LoopTest` has no quotes in it, and Java, `launcher.cmd` and `WindowsArguments` keep the argument with its spaces whole. The test of the `Error` now fails without its fix.
3. **note: `NioTextFiles.glob` and `AccessDeniedException`**: it is right to leave this to the Windows run.
   - The search is T-0166's and in none of the findings 4 to 8; what the Windows run reports belongs to this Task by its description.
   - Whether it happens depends on how that Windows deletes: with a delete that is pending while the search has the directory open, access is denied; where the name goes at once, it is `NoSuchFileException`.
   - Going on after every `AccessDeniedException` would silently leave out directories that exist and cannot be read. A fix has to tell the two apart, for example by looking again after a moment, and can be tried only on Windows.
   - It is a real risk: `aSearchLeavesOutWhatIsDeletedMeanwhile` may fail there, now or then, and that would be a defect of the search, not of the test. The changed test does not hide it, since only the deleting thread rides out a refusal.
4. **note: line ends**: in the worker's copy with CRLF sources, 17 test classes besides `StopSummaryTest` failed too, in `doc`, `template`, `wayfinder` and `workspace` (its log). Whether that is the copy or a real checkout with CRLF was not examined; it does not concern this Task's change. If those fail on Windows, look at the line ends of the checkout first.

## Requested changes

1. `StubAgent.launcher`: start a command that is a path (absolute, or with a separator) as it is, and look only bare names up in `bin/`; say so in the javadoc. Add a test that also fails on Linux without it, for example with an absolute path of a program for which the lookup in `bin/` would find a file, or a unit test of the choice with a Windows path.
2. Look through the way from there on for `LoopTest#theSecondStopReplacesTheSummaryOfTheFirst` and `LoopParallelTest` as they would run on Windows, now that the script would start.

## History

- 2026-12-31T12:32:22.165386966Z r1 agent:reviewer create content — created
- 2026-12-31T12:32:40.948132194Z r2 agent:reviewer revise content — revised
- 2026-12-31T12:32:42.437575190Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
