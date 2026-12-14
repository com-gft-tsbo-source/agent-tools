---
id: T-01M9TAKP4DAT5BB4TJVC7HYCTC
handle: T-0121
type: task
title: Non-ASCII arguments through the launcher
status: draft
revision: 1
created: 2026-12-14T13:06:57.832096100Z
updated: 2026-12-14T13:06:57.832096100Z
author: agent:meta
refs:
  - id: T-01M96HB4XP2YA1DXKEGVRKHMVS
    rel: depends-on
    handle: T-0110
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
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 1 of the phase file (input `phase`): inline arguments reach the Tools intact on Windows, as [Non-ASCII arguments on Windows](roadmap/ticket/TICKET-0154-non-ascii-arguments-on-windows.md) (input `decision`) decides and [Detailing P6](roadmap/ticket/TICKET-0156-detailing-p6.md) (input `detailing`) pins down.

- `bin/launcher.sh` writes the arguments unchanged as UTF-8, each ended by a NUL, into a temporary file, names it to the JVM in an environment variable and removes it when the JVM ends; `main` in `common` reads its arguments from that file instead of its `argv` when the variable is set. One path on every platform.
- `bin/launcher.cmd` exists too: check whether it can follow item 1 of the decision. If it cannot hand the arguments over intact, open a ticket for it (it does not block this Task) and name it in the finish summary.
- The guard of [Replacement characters from another clone](roadmap/ticket/TICKET-0148-replacement-characters-from-another-clon.md) (input `encoding`) item 3 stays as it is.
- Test end to end: an arrow, a check mark and CJK text sent through `at-task log` come back intact; on Windows the test runs through Git Bash. Describe the hand-over in `tools/CLAUDE.md`.

## History

- 2026-12-14T13:06:57.773651500Z r1 agent:meta create content — created
