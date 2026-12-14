---
id: TICKET-01M9TDSE2GY4W4H4HTEA4PHNHF
handle: TICKET-0158
type: ticket
title: A launcher without a writable TMPDIR
status: open
revision: 1
created: 2026-12-14T14:02:31.955441600Z
updated: 2026-12-14T14:02:31.955441600Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# A launcher without a writable TMPDIR

## Question

Since [Non-ASCII arguments on Windows](TICKET-0154-non-ascii-arguments-on-windows.md) (built in T-0121), `bin/launcher.sh` writes the arguments into a file from `mktemp` and stops when it cannot create one (`at-task: cannot create a temporary file for the arguments (TMPDIR)`). Where neither `TMPDIR` nor `/tmp` is writable, every `dist/bin/at-*` call through the sh launcher fails before the Tool runs. On the maintainer's Windows machine this hits the human's hand-offs: `! bash dist/bin/at-task approve …`, as the Prompts ask for it, fails unless the human prefixes `TMPDIR=<a writable directory>`, and an agent's shell needs `export TMPDIR=…` first. Before T-0121 these calls needed nothing.

What should the launcher do when it cannot create the file? Options seen so far: fall back to further directories (`$HOME`, the Workspace's `.agent-tools/`, the installation's directory); fall back to passing the arguments on the command line as before, with the old loss of non-ASCII characters on Windows and a warning; or keep refusing, with a message that names the fix. Whether the hand-off wording of the Prompts and CLAUDE.md's gotchas change with it follows from the answer. Expected before the prompt-runner runs Tools headless in P6.

## History

- 2026-12-14T14:02:31.792491700Z r1 agent:coder ticket create content — created
