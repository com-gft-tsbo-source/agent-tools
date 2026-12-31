---
id: REVIEW-01MB629V8TJXN7YM9VGQQC7H3S
handle: REVIEW-0169
type: review-report
title: Review of T-0169
status: review
revision: 3
content-revision: 2
created: 2026-12-31T12:48:21.790434353Z
updated: 2026-12-31T12:48:36.929039785Z
author: agent:reviewer
refs:
  - id: T-01MB5Y9M69Y4DE79P5GGX5E9FY
    rel: reviews
    handle: T-0169
    revision: 13
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-31T12:48:36.928745286Z
  revision: 3
---
# Review of T-0169

## Summary

Third review, after the rework that followed REVIEW-0168. It checked that rework in depth, read the product change of the whole Task once more, and traced `LoopTest` and `LoopParallelTest` as they would run on Windows. Nothing was run on Windows.

- Since REVIEW-0168 only `StubAgent.java` and the new `StubAgentTest.java` changed, besides the Task's file.
- Full `mvn verify`: green, 2592 tests, 0 failures, 0 errors, 1 skipped (Windows only), 4:49 min; `StubAgentTest` 11, `LoopTest` 42, `LoopParallelTest` 15. `at-template lint --dir prompts` and `at-task lint`: no issues.
- `StubAgent.launcher` compiled without its check for a path looks every path up in `bin/`, those of `StubAgentTest` tried (5 forms) included, so the test fails on Linux without the fix. With it, the stub started `/bin/bash` as given and `at-task` from `dist/bin`.

Verdict: approved; both changes REVIEW-0168 requested are done, and nothing in the Task was found wrong.

## Findings

1. **settled: the `stub` starts a path as it is** (`StubAgent.java`, `launcher`). A path is told by its text, before any `Path.of`, so the `InvalidPathException` of REVIEW-0168 finding 1 cannot occur. Bare names go to `bin/` as before, with `.cmd` on Windows. The javadoc says so.
2. **settled: the way from there on, by reading.**
   - `bash` gets its script as `C:/...`, and the scripts have `\n` line ends whatever the checkout has.
   - In them `at-*` is the `sh` launcher, found through the installation's `bin/`, which the prompt-runner puts first on the `PATH`; it hands the arguments over in a file, so the question with the line break stays whole.
   - What the stub calls through a `.cmd` launcher in `LoopTest` has no quotes, line breaks or percent signs in it.
   - The tests that send signals are disabled there.
3. **note: what only the Windows run can show.**
   - `LoopParallelTest`: several launchers and the loop read and replace the same files at once. A refused replace is retried for a while, a refused read is not.
   - `NioTextFiles.glob` beside a delete (REVIEW-0168 finding 3).
   - `compgen -G` and the waiting loops with `C:/...` paths in Git Bash, and their speed.
   - Whether other tests depend on the line ends of the checkout (REVIEW-0168 finding 4).
4. **note: start that build from the Bash tool**, as CLAUDE.md says. `LoopFixture.cliAs` sets the variable `PATH`; where the build's own is named `Path`, as from PowerShell or cmd, an Agent's process may get both, and `at-*` in a script may then not be found. `RunCommandTest` has the same limit according to the worker. If `LoopParallelTest` fails with "command not found", look there first.

## Requested changes

None.

## History

- 2026-12-31T12:48:21.727217962Z r1 agent:reviewer create content — created
- 2026-12-31T12:48:35.455022508Z r2 agent:reviewer revise content — revised
- 2026-12-31T12:48:36.929039785Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
