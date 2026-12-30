---
id: T-01MB46T3SS97SPHT6QSP9BJ14W
handle: T-0157
type: task
title: The launchers
status: draft
revision: 1
created: 2026-12-30T19:28:40.253364229Z
updated: 2026-12-30T19:28:40.253364229Z
author: agent:meta
refs:
  - id: T-01MB46T0Q6F4SRS7Y4T98ST8C8
    rel: depends-on
    handle: T-0156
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
rework: 0
attempts: 0
blockers: []
---
Build the three decisions on the launchers, which amend [TICKET-0154](roadmap/ticket/TICKET-0154-non-ascii-arguments-on-windows.md) (input `t0154`): [TICKET-0158](roadmap/ticket/TICKET-0158-a-launcher-without-a-writable-tmpdir.md) (input `t0158`), the fallback directories for the argument file in `bin/launcher.sh`; [TICKET-0157](roadmap/ticket/TICKET-0157-non-ascii-arguments-through-launcher-cmd.md) (input `t0157`), `bin/launcher.cmd` handing over to the sh launcher through Git Bash; [TICKET-0162](roadmap/ticket/TICKET-0162-launcherargumentstest-under-a-non-utf-8.md) (input `t0162`), `LauncherArgumentsTest` independent of the build's locale.

Tests: the sh launcher with an unwritable `TMPDIR` and `/tmp` falls back in the decided order, and refuses with the named fix when all fail; `LauncherArgumentsTest` passes under `LC_ALL=C` and under `C.UTF-8`. `launcher.cmd` cannot be tested on Linux: write into the finish summary the exact commands with which the human checks it on Windows at the P7 review. Correct the notes on `TMPDIR` in `CLAUDE.md`.

## History

- 2026-12-30T19:28:40.195572969Z r1 agent:meta create content — created
