---
id: TICKET-01M9TCHSJTNNFV7PTFMX3RV9XQ
handle: TICKET-0157
type: ticket
title: Non-ASCII arguments through launcher.cmd
status: resolved
revision: 3
created: 2026-12-14T13:40:52.982178300Z
updated: 2026-12-30T19:27:13.453342974Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9FY6HF3BG8VXGN98P3HYYZZ
    rel: derives-from
    handle: TICKET-0154
  - id: TICKET-01M9FY6HF3BG8VXGN98P3HYYZZ
    rel: amends
    handle: TICKET-0154
kind: grilling
gist: '`launcher.cmd` hands over to the sh launcher when it finds Git Bash; without
  it, it runs as before with a documented limitation; the human checks it on Windows'
resolved: 2026-12-30T19:27:13.449124425Z
---
# Non-ASCII arguments through launcher.cmd

## Question

TICKET-0154 item 1 hands the arguments to the JVM in a NUL-separated UTF-8 file, written by bin/launcher.sh. bin/launcher.cmd cannot follow it: cmd.exe has no way to write NUL bytes, splits %* by its own rules (quotes, ^, %, !) rather than the arguments the caller passed, and converts through the console code page, so the arguments still reach the JVM decoded in the ANSI code page. Tested on 2026-12-14 (T-0121): an arrow, a check mark and CJK text passed to dist\bin\at-task.cmd log arrive as '?'; the same text through dist/bin/at-task (Git Bash, from PowerShell too) arrives intact. Since T-0121, launcher.cmd only clears AGENT_TOOLS_ARGS_FILE so that it never reads a calling launcher.sh's file. How do the .cmd launchers keep non-ASCII arguments intact, or refuse them: delegate to bash when Git Bash is installed, a PowerShell launcher that writes the file, a documented limitation (use the sh launchers on Windows), or dropping the .cmd launchers?

## Resolution

Decided with the human on 2026-12-30 in the Detailing of P7 (T-0136, its Clarifications hold the questions); built in P7. Amends [Non-ASCII arguments on Windows](TICKET-0154-non-ascii-arguments-on-windows.md) (items 1 and 4).

1. `bin/launcher.cmd` hands the call over to the sh launcher of the same Executable when it finds Git Bash, by the search the exec adapter uses: the first `bash.exe` on the `PATH` that is not WSL's, else the one of the Git installation whose `git.exe` is there.
2. Without Git Bash it runs as today, and the limitation (non-ASCII arguments may be lost) is documented.
3. Not chosen: a PowerShell launcher that writes the file, refusing non-ASCII arguments, dropping the `.cmd` launchers.
4. Linux cannot test it: the human checks it once on Windows, at the P7 review.

## History

- 2026-12-14T13:40:52.912978800Z r1 agent:coder ticket create content — created
- 2026-12-30T19:27:12.291930879Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-30T19:27:13.449534074Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
