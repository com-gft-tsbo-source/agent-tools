---
id: TICKET-01M9TCHSJTNNFV7PTFMX3RV9XQ
handle: TICKET-0157
type: ticket
title: Non-ASCII arguments through launcher.cmd
status: open
revision: 1
created: 2026-12-14T13:40:52.982178300Z
updated: 2026-12-14T13:40:52.982178300Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9FY6HF3BG8VXGN98P3HYYZZ
    rel: derives-from
    handle: TICKET-0154
kind: grilling
---
# Non-ASCII arguments through launcher.cmd

## Question

TICKET-0154 item 1 hands the arguments to the JVM in a NUL-separated UTF-8 file, written by bin/launcher.sh. bin/launcher.cmd cannot follow it: cmd.exe has no way to write NUL bytes, splits %* by its own rules (quotes, ^, %, !) rather than the arguments the caller passed, and converts through the console code page, so the arguments still reach the JVM decoded in the ANSI code page. Tested on 2026-12-14 (T-0121): an arrow, a check mark and CJK text passed to dist\bin\at-task.cmd log arrive as '?'; the same text through dist/bin/at-task (Git Bash, from PowerShell too) arrives intact. Since T-0121, launcher.cmd only clears AGENT_TOOLS_ARGS_FILE so that it never reads a calling launcher.sh's file. How do the .cmd launchers keep non-ASCII arguments intact, or refuse them: delegate to bash when Git Bash is installed, a PowerShell launcher that writes the file, a documented limitation (use the sh launchers on Windows), or dropping the .cmd launchers?

## History

- 2026-12-14T13:40:52.912978800Z r1 agent:coder ticket create content — created
