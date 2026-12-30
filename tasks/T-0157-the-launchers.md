---
id: T-01MB46T3SS97SPHT6QSP9BJ14W
handle: T-0157
type: task
title: The launchers
status: done
revision: 8
created: 2026-12-30T19:28:40.253364229Z
updated: 2026-12-30T21:18:57.663266224Z
author: agent:meta
refs:
  - id: T-01MB46T0Q6F4SRS7Y4T98ST8C8
    rel: depends-on
    handle: T-0156
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: input
    handle: TICKET-0198
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9TCHSJTNNFV7PTFMX3RV9XQ
    rel: input
    handle: TICKET-0157
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TDSE2GY4W4H4HTEA4PHNHF
    rel: input
    handle: TICKET-0158
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MAKSQWN80NKN03170Z6MB2ZY
    rel: input
    handle: TICKET-0162
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9FY6HF3BG8VXGN98P3HYYZZ
    rel: input
    handle: TICKET-0154
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB46R1CSCJVAQSMBC2B4ZFAR
    rel: detailed-by
    handle: TICKET-0198
    pins:
      preflight:
        revision: 4
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0157
    glob: roadmap/ticket/TICKET-0157-*.md
  - name: t0158
    glob: roadmap/ticket/TICKET-0158-*.md
  - name: t0162
    glob: roadmap/ticket/TICKET-0162-*.md
  - name: t0154
    glob: roadmap/ticket/TICKET-0154-*.md
outputs:
  - path: bin/launcher.sh
  - path: bin/launcher.cmd
  - path: CLAUDE.md
  - path: tools/CLAUDE.md
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/adapter/cli/Launcher.java
  - path: assembly/src/test/java/com/gft/tsbo/agenttools/assembly/LauncherArgumentsTest.java
  - path: .github/workflows/verify.yml
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Build the three decisions on the launchers, which amend [TICKET-0154](roadmap/ticket/TICKET-0154-non-ascii-arguments-on-windows.md) (input `t0154`):

1. [TICKET-0158](roadmap/ticket/TICKET-0158-a-launcher-without-a-writable-tmpdir.md) (input `t0158`): the fallback directories for the arguments file in `bin/launcher.sh`.
2. [TICKET-0157](roadmap/ticket/TICKET-0157-non-ascii-arguments-through-launcher-cmd.md) (input `t0157`): `bin/launcher.cmd` hands over to the sh launcher of the same Executable through Git Bash, found by the rules of `ShellFinder`; without Git Bash it runs as today. Never pass `%*` to `bash.exe`: it splits a command line from cmd by its own rules, replaces an unquoted `@file` by the file's content and expands wildcards. Instead `launcher.cmd` puts its raw argument text into an environment variable and starts the sh launcher without arguments; the sh launcher writes the text to the arguments file, and `common`'s `Launcher` splits it by the Windows rules that `java.exe` applies, without wildcard expansion. The variable must not reach the processes a Tool starts, whose launchers would read it as theirs.
3. [TICKET-0162](roadmap/ticket/TICKET-0162-launcherargumentstest-under-a-non-utf-8.md) (input `t0162`): `LauncherArgumentsTest` passes its text through a UTF-8 script file, independent of the build's locale. `.github/workflows/verify.yml` sets `LC_ALL: C` instead of `C.UTF-8`, so that CI guards it.

Tests: the sh launcher with an unwritable `TMPDIR` and `/tmp` falls back in the decided order, and refuses with the named fix when all fail; the raw argument text through the sh launcher and its splitting in `Launcher` (quotes, `\"`, backslashes, empty arguments, `@file`, wildcards, non-ASCII text); `LauncherArgumentsTest` passes under `LC_ALL=C` and under `C.UTF-8`. The final `mvn verify` runs under `LC_ALL=C`.

`launcher.cmd` cannot be tested on Linux: write into the finish summary the exact commands with which the human checks it on Windows at the P7 review, among them non-ASCII text and `--body @file`, through the `.cmd` launcher and through `bash dist/bin/at-...` from PowerShell.

Documentation: in `CLAUDE.md` correct the note on `TMPDIR` for the `dist/bin` launchers, keep the one for `scripts/skills/`, whose scripts call `mktemp` themselves, and add to the Windows gotchas that from PowerShell `--body @file` goes through `dist\bin\at-<name>.cmd`, since bash replaces `@file` before the sh launcher starts. In `tools/CLAUDE.md` bring the description of both launchers up to date; the limitation without Git Bash (non-ASCII arguments may be lost) stands there and in a comment in `launcher.cmd`.

## Clarifications

### C1 — 2026-12-30T21:04:03.466551445Z preflight [agent, grilling]

**Question**: How does launcher.cmd pass the arguments to bash? [Task]

**Answer**: It puts its raw argument text into an environment variable and starts the sh launcher without arguments; the sh launcher writes the text to the arguments file, and Launcher splits it by the Windows rules java.exe applies, without wildcard expansion.

**Why**: Git Bash splits a command line from cmd itself: it replaces an unquoted @file by the file's content and expands wildcards, so %* would break --body @file; the splitting in Java can be tested on Linux.

### C2 — 2026-12-30T21:04:06.336946391Z preflight [agent, grilling]

**Question**: Does this Task do anything about @file through 'bash dist/bin/at-...' from PowerShell? [Task]

**Answer**: It only documents it: a note in the Windows gotchas of CLAUDE.md to use dist\bin\at-<name>.cmd for --body @file from PowerShell; the human's Windows check covers both ways.

**Why**: bash replaces the argument before the script starts, so the sh launcher cannot prevent it.

### C3 — 2026-12-30T21:04:09.210613608Z preflight [agent, grilling]

**Question**: Where do the notes on the launchers go, and which outputs are added? [Task]

**Answer**: The limitation without Git Bash goes into tools/CLAUDE.md and a comment in launcher.cmd; CLAUDE.md gets its note on the dist/bin launchers corrected and keeps the one on scripts/skills/. Added outputs: tools/CLAUDE.md, Launcher.java, LauncherArgumentsTest.java.

**Why**: tools/CLAUDE.md describes both launchers and would become wrong; the skill scripts still call mktemp themselves.

### C4 — 2026-12-30T21:04:12.253987978Z preflight [agent, grilling]

**Question**: Is the LC_ALL: C.UTF-8 of verify.yml kept? [Task]

**Answer**: It becomes LC_ALL: C; the final mvn verify runs under LC_ALL=C and LauncherArgumentsTest also under C.UTF-8.

**Why**: Every CI run then guards the fix of TICKET-0162.

## History

- 2026-12-30T19:28:40.195572969Z r1 agent:meta create content — created
- 2026-12-30T21:02:08.819765403Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-30T21:04:03.466551445Z agent:coder log lifecycle — decision C1 [agent, grilling]
- 2026-12-30T21:04:06.336946391Z agent:coder log lifecycle — decision C2 [agent, grilling]
- 2026-12-30T21:04:09.210613608Z agent:coder log lifecycle — decision C3 [agent, grilling]
- 2026-12-30T21:04:12.253987978Z agent:coder log lifecycle — decision C4 [agent, grilling]
- 2026-12-30T21:04:16.741972368Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-30T21:04:20.597162199Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight: launcher.cmd hands its raw argument text over in an environment variable since bash.exe would replace @file and expand wildcards; outputs, tests, notes and the CI locale completed; waiting for approval
- 2026-12-30T21:05:27.989652574Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-30T21:06:15.887678075Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-30T21:08:55.469013059Z agent:coder log lifecycle — Built the fallback directories, the hand-over from launcher.cmd and the splitting in Launcher; tests written first; notes in CLAUDE.md and tools/CLAUDE.md, verify.yml under LC_ALL=C
- 2026-12-30T21:17:32.499240580Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: The sh launcher falls back to $TEMP, $HOME and the installation, launcher.cmd hands its unsplit argument text to it through Git Bash, and mvn verify is green under LC_ALL=C (LauncherArgumentsTest, RunCommandTest and ExecuteRunTest also under C.UTF-8). Beyond the outputs, look at WindowsArguments.java and its test, and at ExecuteRunTest and RunCommandTest, which depended on the locale too and were fixed. launcher.cmd is untested; the human checks it on Windows at the P7 review, in PowerShell after a build: (1) $d = "C:\Users\tsbo\Projects\agent-tools"; mkdir $env:TEMP\at-check\.agent-tools; cd $env:TEMP\at-check; Set-Content -Encoding ascii body.json "{}"; (2) & "$d\dist\bin\at-task.cmd" create --title Probe --no-preflight --body "@body.json" [exit 0]; (3) & "$d\dist\bin\at-task.cmd" log T-0001 --message "cmd → ✓ 漢字 * a?"; (4) bash "$d/dist/bin/at-task" log T-0001 --message "bash → ✓ 漢字"; (5) $env:TMPDIR = "C:/gone"; bash "$d/dist/bin/at-task" log T-0001 --message "no TMPDIR"; Remove-Item Env:TMPDIR; (6) bash "$d/dist/bin/at-task" update T-0001 --revision 1 --body "@body.json" [expected to go wrong: bash replaces @body.json by its content, as CLAUDE.md warns]; (7) & "$d\dist\bin\at-task.cmd" show T-0404; $LASTEXITCODE [3]; (8) & "$d\dist\bin\at-task.cmd" show T-0001 [the History holds the three messages of 3 to 5 intact]; (9) in a new window, without Git Bash: $env:PATH = "$env:SystemRoot\System32;$env:JAVA_HOME\bin"; cd $env:TEMP\at-check; & "C:\Users\tsbo\Projects\agent-tools\dist\bin\at-task.cmd" show T-0001 [still works].; waiting for review
- 2026-12-30T21:18:57.662917686Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0155
