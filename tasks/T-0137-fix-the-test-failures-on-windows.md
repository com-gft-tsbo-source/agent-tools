---
id: T-01MB0PRNH9XC51Z6J8TEE44VK4
handle: T-0137
type: task
title: Fix the test failures on Windows
status: done
revision: 9
created: 2026-12-29T10:50:32.365920328Z
updated: 2026-12-29T13:17:51.353552286Z
author: agent:meta
refs:
  - id: T-01M9TAP34NJ4JX5133DFTQDKJK
    rel: depends-on
    handle: T-0134
  - id: TICKET-01MB0T8C68FX9JK10C36MH76ZQ
    rel: input
    handle: TICKET-0182
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: input
    handle: TICKET-0012
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M9TAEJ4Y18639PGVR2MB9BGK
    rel: input
    handle: TICKET-0155
    via:
      - glob
    pins:
      preflight:
        revision: 3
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
  - name: bash
    glob: roadmap/ticket/TICKET-0182-*.md
  - name: shell
    glob: roadmap/ticket/TICKET-{0012,0155}-*.md
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
outputs:
  - path: tools/doc/src/test/java/com/gft/tsbo/agenttools/doc/LifecycleCliTest.java
  - path: tools/workspace/src/test/java/com/gft/tsbo/agenttools/workspace/InitCliTest.java
  - path: tools/facts/src/test/java/com/gft/tsbo/agenttools/facts/FindCliTest.java
  - path: assembly/src/test/java/com/gft/tsbo/agenttools/assembly/ScratchDist.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/adapter/system/ProcessShell.java
  - path: tools/prompt-runner/src/main/resources/openapi.yaml
  - path: architecture/README.md
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 5
  policy: v2
---
Make `mvn verify` green on Windows, as finding 2 of the P6 review (input `review`) and T-0135 require. The human's complete run on Windows at `47b9177` (2026-12-29, `-Dmaven.test.failure.ignore=true`) gave 10 failures in 2057 tests, with 6 skipped: `doc` 1, `facts` 1, `workspace` 1, `assembly` 7. `common`, `roadmap`, `prompt-runner`, `hello`, `task`, `template`, `wayfinder` and `migrate` had none. They have three causes:

1. **A test that relies on another class** (`doc`): `LifecycleCliTest$Lifecycle#anAnalysisIsCreatedAndSubmittedWithAtDoc` (input `test`) uses `T-0013` without registering it. `FakeTaskModule` keeps its Tasks in static fields, so it passes only when a class before it in the same JVM left `T-0013` there; the order of the classes differs on Windows. Reproduced on Linux with `-DreuseForks=false`, where it is the only failure of `doc`. Fix the test: its `setUp` calls `FakeTaskModule.reset()` and registers `T-0013`, as `DocCliTest` does.
2. **A path compared with `/`** (`workspace`): `InitCliTest$TheDirectory#mayLieInAnotherWorkspaceWithAWarning` filters with `startsWith("workspaces/inner/")` what Windows lists as `workspaces\inner\…`, so the inner Workspace's own files count as written to the outer one. Fix the test.
3. **`bash` is WSL's** (`facts` 1, `assembly` 7): `FindCliTest#aSetGeneratedFromFindFeedsALoop`; `LauncherArgumentsTest` (both tests); `RunCommandTest#aCommandThatSucceedsFinishesItsTask`, `#aCommandCanRaiseABlockerUnderItsOwnName`, `#aCommandReadsAnEmptyStdinInTheWorkspaceRoot`; `RunTicketTest$Interactive` (both tests). Their output has `wsl: Failed to translate …` and `/bin/bash: C:/…: No such file or directory`: a process started as `bash` got WSL's, although Git's directory is on the `PATH`. Probable reason, to be confirmed: Windows looks in `System32`, where WSL's `bash.exe` lies, before the `PATH`. WSL's bash knows no `C:/` paths and gets neither the environment nor the launchers, and the tests' own check for bash (`bash -c true`) accepts it.
   This reaches the product: `task.shell` defaults to `bash` (`ProcessShell` of `at-task`, `ExecAdapter` of `at-prompt-runner`). Build what [Which bash the Tools run on Windows](roadmap/ticket/TICKET-0182-which-bash-the-tools-run-on-windows.md) (input `bash`) decides, test-first: one small class in `common` picks the shell from the configured name, the operating system, the `PATH` and the files there, and both Tools use it. Its unit tests give it a made-up `PATH`, so they run on Linux too: WSL's bash skipped in both places, Git's `bin` on the `PATH`, only Git's `cmd` there, none found, a name with a path, another shell, another system. The tests of `facts` and `assembly` that start `bash` find it through the same class and are skipped where there is none, also in `ScratchDist.bash()` and the check of `SetsAndLoopsCliTest`. The help of `at-prompt-runner run` and README say how bash is found; `tools/CLAUDE.md` names the class. On the branch `p6/close-p6` the README row `prompt-runner` and the paragraph `tools/task` of `tools/CLAUDE.md` are already changed, so write elsewhere in both files.
4. **The first flaw elsewhere**: run the tests of the other modules once with `-DreuseForks=false` and fix every test that fails only there in the same way.

Work on the branch `p6/windows-tests`, which holds this Task already.

Checks: `mvn verify` green on Linux, and the tests of every module green with `-DreuseForks=false`. Causes 2 and 3 show only on Windows: the Task finishes once Linux is green, and the human runs `mvn verify` on Windows on the pushed branch as part of the review and approves only if it is green; T-0135 takes that result in place of a run on main. The finish summary asks for it.

## History

- 2026-12-29T10:50:32.301411704Z r1 agent:meta create content — created
- 2026-12-29T11:25:00.101335924Z r2 agent:meta update content {description} — updated
- 2026-12-29T11:48:13.348571718Z r3 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-29T11:51:58.309438326Z r4 agent:meta refine content {description, outputs, inputs} — refined
- 2026-12-29T11:52:00.897844677Z agent:meta log lifecycle — Preflight Q1 and Q2: which bash the Tools take on Windows and what happens without one, TICKET-0182 (human)
- 2026-12-29T11:52:03.987102003Z agent:meta log lifecycle — Preflight Q3: one class in common picks the shell for at-task and at-prompt-runner, unit-tested with a made-up PATH; the tests of facts and assembly use it and are skipped without a bash; help and README say how bash is found (human)
- 2026-12-29T11:52:07.182444048Z agent:meta log lifecycle — Preflight Q4: the Task finishes once Linux is green; the human runs mvn verify on Windows on the pushed branch before approving, and T-0135 takes that result (human)
- 2026-12-29T11:52:12.221229459Z r5 agent:meta [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled four points with the human: which bash the Tools take on Windows and what happens without one (TICKET-0182), one class in common for both Tools and the tests, and the Windows run on the branch as part of the review; inputs and outputs added.; waiting for approval
- 2026-12-29T11:53:41.034436206Z r6 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T11:53:57.568449956Z r7 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T12:22:03.716990886Z r8 agent:coder [in-progress → in-review] finish lifecycle — finished: All three causes fixed: LifecycleCliTest registers T-0013 itself; InitCliTest compares paths with either separator; ShellFinder in common picks the bash on Windows as TICKET-0182 decides, used by at-task, at-prompt-runner and every test that starts bash. No other test failed with -DreuseForks=false. On Linux mvn verify and the run with -DreuseForks=false are green, 2076 tests each. To review: run mvn verify on Windows on the pushed branch p6/windows-tests and approve only if it is green; causes 2 and 3 show only there.; waiting for review
- 2026-12-29T12:59:18.318923072Z agent:coder log lifecycle — Windows at 0382c52: 1 failure of 2076 left, RunCommandTest#aCommandCanRaiseABlockerUnderItsOwnName. Cause: on Windows Java does not escape the quotes inside an argument, so bash got a command with double quotes in pieces. Fixed: ShellFinder builds the command line for at-task and at-prompt-runner and quotes the script as bash, cmd or PowerShell reads it. Linux is green again both ways; the Windows run is to be repeated on the new commit before approving.
- 2026-12-29T13:17:51.352894359Z r9 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0133
- 2026-12-29T13:18:28.120095995Z agent:coder log lifecycle — Windows at 5c0a1da: mvn verify green (reported by the human).
