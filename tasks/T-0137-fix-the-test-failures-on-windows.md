---
id: T-01MB0PRNH9XC51Z6J8TEE44VK4
handle: T-0137
type: task
title: Fix the test failures on Windows
status: draft
revision: 2
created: 2026-12-29T10:50:32.365920328Z
updated: 2026-12-29T11:25:00.102355779Z
author: agent:meta
refs:
  - id: T-01M9TAP34NJ4JX5133DFTQDKJK
    rel: depends-on
    handle: T-0134
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-6-review.md
  - name: test
    glob: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/LifecycleCliTest.java
  - name: claude
    glob: '{CLAUDE.md,tools/CLAUDE.md}'
outputs:
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/LifecycleCliTest.java
rework: 0
attempts: 0
blockers: []
---
Make `mvn verify` green on Windows, as finding 2 of the P6 review (input `review`) and T-0135 require. The human's complete run on Windows at `47b9177` (2026-12-29, `-Dmaven.test.failure.ignore=true`) gave 10 failures in 2057 tests, with 6 skipped: `doc` 1, `facts` 1, `workspace` 1, `assembly` 7. `common`, `roadmap`, `prompt-runner`, `hello`, `task`, `template`, `wayfinder` and `migrate` had none. They have three causes:

1. **A test that relies on another class** (`doc`): `LifecycleCliTest$Lifecycle#anAnalysisIsCreatedAndSubmittedWithAtDoc` (input `test`) uses `T-0013` without registering it. `FakeTaskModule` keeps its Tasks in static fields, so it passes only when a class before it in the same JVM left `T-0013` there; the order of the classes differs on Windows. Reproduced on Linux with `-DreuseForks=false`, where it is the only failure of `doc`. Fix the test: its `setUp` calls `FakeTaskModule.reset()` and registers `T-0013`, as `DocCliTest` does.
2. **A path compared with `/`** (`workspace`): `InitCliTest$TheDirectory#mayLieInAnotherWorkspaceWithAWarning` filters with `startsWith("workspaces/inner/")` what Windows lists as `workspaces\inner\…`, so the inner Workspace's own files count as written to the outer one. Fix the test.
3. **`bash` is WSL's** (`facts` 1, `assembly` 7): `FindCliTest#aSetGeneratedFromFindFeedsALoop`; `LauncherArgumentsTest` (both tests); `RunCommandTest#aCommandThatSucceedsFinishesItsTask`, `#aCommandCanRaiseABlockerUnderItsOwnName`, `#aCommandReadsAnEmptyStdinInTheWorkspaceRoot`; `RunTicketTest$Interactive` (both tests). Their output has `wsl: Failed to translate …` and `/bin/bash: C:/…: No such file or directory`: a process started as `bash` got WSL's, although Git's directory is on the `PATH`. Probable reason, to be confirmed: Windows looks in `System32`, where WSL's `bash.exe` lies, before the `PATH`. WSL's bash knows no `C:/` paths and gets neither the environment nor the launchers, and the tests' own check for bash (`bash -c true`) accepts it.
   This reaches the product: `task.shell` defaults to `bash` (`ProcessShell` of `at-task`, `ExecAdapter` of `at-prompt-runner`), so on Windows with WSL installed the commands of Sets, Loops and Command Tasks run in WSL. No ticket decides this. **The Preflight settles it with the human**: does the product look for a bash other than WSL's when `task.shell` is a bare `bash` on Windows (and what if there is none), or does it stay as it is, with `task.shell` set to Git's `bash.exe` by the human and only the tests looking for it? The outputs follow from the answer.
4. **The first flaw elsewhere**: run the tests of the other modules once with `-DreuseForks=false` and fix every test that fails only there in the same way.

Checks: `mvn verify` green on Linux, and the tests of every module green with `-DreuseForks=false`. Causes 2 and 3 show only on Windows, so the human runs `mvn verify` there on the branch before the merge; T-0135 takes that result.

## History

- 2026-12-29T10:50:32.301411704Z r1 agent:meta create content — created
- 2026-12-29T11:25:00.101335924Z r2 agent:meta update content {description} — updated
