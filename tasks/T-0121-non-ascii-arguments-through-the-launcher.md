---
id: T-01M9TAKP4DAT5BB4TJVC7HYCTC
handle: T-0121
type: task
title: Non-ASCII arguments through the launcher
status: done
revision: 8
created: 2026-12-14T13:06:57.832096100Z
updated: 2026-12-14T13:45:49.446726500Z
author: agent:meta
refs:
  - id: T-01M96HB4XP2YA1DXKEGVRKHMVS
    rel: depends-on
    handle: T-0110
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9FY6HF3BG8VXGN98P3HYYZZ
    rel: input
    handle: TICKET-0154
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9CX02P4E3P1V86QBE014YGF
    rel: input
    handle: TICKET-0148
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0154-*.md
  - name: encoding
    glob: roadmap/ticket/TICKET-0148-*.md
outputs:
  - path: bin/launcher.sh
  - path: bin/launcher.cmd
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 1 of the phase file (input `phase`): inline arguments reach the Tools intact on Windows, as [Non-ASCII arguments on Windows](roadmap/ticket/TICKET-0154-non-ascii-arguments-on-windows.md) (input `decision`) decides and [Detailing P6](roadmap/ticket/TICKET-0156-detailing-p6.md) (input `detailing`) pins down.

- `bin/launcher.sh` writes the arguments unchanged as UTF-8, each ended by a NUL, into a temporary file, names it to the JVM in the environment variable `AGENT_TOOLS_ARGS_FILE` and removes it when the JVM ends; `main` in `common` (`Launcher`) reads its arguments from that file instead of its `argv` when the variable is set. One path on every platform.
- The script: the file comes from `mktemp` (if that fails, the launcher stops with a message before java starts), is written with `printf '%s\0' "$@"`, and a `trap` on EXIT, INT and TERM removes it; java runs without `exec`, and the launcher exits with java's exit code; stdin, stdout and stderr pass through unchanged.
- The file in `main`: a set variable whose file cannot be read is an internal error (exit 1, a Problem on stderr); bytes that are not valid UTF-8 are decoded with replacement, so the guard of [Replacement characters from another clone](roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) (input `encoding`) item 3 refuses them (exit 2). That guard stays as it is.
- `bin/launcher.cmd` clears `AGENT_TOOLS_ARGS_FILE` after its `setlocal`, so a child started through it never reads a parent's file; `ProcessShell` stays unchanged. Check also whether `launcher.cmd` can follow item 1 of the decision; if it cannot hand the arguments over intact, open a ticket for it (it does not block this Task) and name it in the finish summary.
- Test end to end in `assembly`: the test builds a scratch dist (the launcher from `bin/launcher.sh` with `@EXECUTABLE@` replaced as `WriteLaunchers` does, `lib/` holding the jars of the test class path) and sends an arrow, a check mark and CJK text through `bash bin/at-task log` in a scratch Workspace, then reads them back intact with `at-task show`; on Windows it runs through Git Bash, and without bash it is skipped (`assumeTrue`, as `SetsAndLoopsCliTest` does). Unit tests in `common` cover reading the file, the unreadable file and invalid UTF-8. Describe the hand-over in `tools/CLAUDE.md`.

## History

- 2026-12-14T13:06:57.773651500Z r1 agent:meta create content — created
- 2026-12-14T13:25:44.311464900Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-14T13:28:15.757737300Z r3 agent:coder refine content {outputs, description} — refined
- 2026-12-14T13:28:18.586900500Z agent:coder log lifecycle — Preflight: the end-to-end test lives in assembly and runs bash bin/at-task against a scratch dist built from bin/launcher.sh and the test class path's jars, skipped without bash
- 2026-12-14T13:28:21.907690600Z agent:coder log lifecycle — Preflight: launcher.cmd clears AGENT_TOOLS_ARGS_FILE so children never read a parent's file; ProcessShell unchanged
- 2026-12-14T13:28:25.313860200Z agent:coder log lifecycle — Preflight: the variable is named AGENT_TOOLS_ARGS_FILE
- 2026-12-14T13:28:28.777085700Z agent:coder log lifecycle — Preflight: an unreadable file is an internal error (exit 1); invalid UTF-8 is decoded with replacement and refused by the TICKET-0148 guard
- 2026-12-14T13:28:32.020997800Z agent:coder log lifecycle — Preflight: launcher.sh uses mktemp, printf NUL-terminated, a trap on EXIT INT TERM, runs java without exec and exits with its code
- 2026-12-14T13:28:41.872735500Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled five points with the human (the variable AGENT_TOOLS_ARGS_FILE, the script's cleanup and exit code, unreadable file and invalid UTF-8, launcher.cmd clearing the variable, the end-to-end test in assembly) and refined the Task with them and the output bin/launcher.cmd.; waiting for approval
- 2026-12-14T13:29:42.743372400Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-14T13:29:54.201441200Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-14T13:41:36.269269800Z agent:coder log lifecycle — launcher.sh hands the arguments over in a NUL-separated UTF-8 file named by AGENT_TOOLS_ARGS_FILE; Launcher.main reads it (handedOver), unit tests in LauncherTest
- 2026-12-14T13:41:39.689799900Z agent:coder log lifecycle — launcher.cmd clears AGENT_TOOLS_ARGS_FILE; it cannot write the file itself (no NUL in cmd, its own splitting of %*, console code page): opened TICKET-0157, tested by hand that it still turns an arrow into ?
- 2026-12-14T13:41:43.142722200Z agent:coder log lifecycle — assembly LauncherArgumentsTest: an arrow, a check mark and CJK text through bash bin/at-task log come back intact, the args file is removed, the exit code passes; runs through Git Bash
- 2026-12-14T13:41:46.779244700Z agent:coder log lifecycle — Documented the hand-over in tools/CLAUDE.md and the TMPDIR gotcha of the Bash tool in CLAUDE.md; mvn verify green
- 2026-12-14T13:41:51.887138100Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Inline arguments reach the Tools intact through bin/launcher.sh (a NUL-separated UTF-8 file named by AGENT_TOOLS_ARGS_FILE, read by Launcher.main), tested end to end through Git Bash; launcher.cmd only clears the variable and cannot hand the arguments over intact, opened TICKET-0157 (non-blocking); reviewer: the launcher now stays alive around java (trap, exit code), and CLAUDE.md gains the TMPDIR gotcha since every dist/bin call from the Bash tool now needs a writable TMPDIR.; waiting for review
- 2026-12-14T13:45:49.445706600Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0119
