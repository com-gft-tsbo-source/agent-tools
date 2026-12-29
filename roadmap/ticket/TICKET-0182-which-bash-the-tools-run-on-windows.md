---
id: TICKET-01MB0T8C68FX9JK10C36MH76ZQ
handle: TICKET-0182
type: ticket
title: Which bash the Tools run on Windows
status: resolved
revision: 3
created: 2026-12-29T11:51:32.813846194Z
updated: 2026-12-29T11:51:54.276059226Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: T-01MB0PRNH9XC51Z6J8TEE44VK4
    rel: derives-from
    handle: T-0137
  - id: TICKET-01M8EGSPY1J6CBXDHV5HQZHCXN
    rel: amends
    handle: TICKET-0012
kind: grilling
gist: 'on Windows a bare `task.shell: bash` is the first `bash.exe` on the `PATH`
  that is not WSL''s, else the one of the Git installation whose `git.exe` is there;
  without one the shell cannot be started, with a message naming the way out; a path
  is used as given.'
resolved: 2026-12-29T11:51:54.267870833Z
---
# Which bash the Tools run on Windows

## Question

Raised in the Preflight of T-0137 (2026-12-29). [Sets and iteration](TICKET-0012-sets-and-iteration.md) runs commands in the shell `task.shell`, by default `bash`, and leaves open which bash that is on Windows. On a Windows machine with WSL, a process started as `bash` was WSL's although Git's directory is on the `PATH`: the commands of Sets, Loops and Command Tasks then know no `C:/` paths, and get neither the environment nor the launchers. Which bash do the Tools take on Windows, and what happens when there is none?

## Resolution

Decided with the human on 2026-12-29 in the Preflight of T-0137; built in T-0137. Amends [Sets and iteration](TICKET-0012-sets-and-iteration.md) (the default shell `bash` of its `command` generators), and holds for the exec adapter of [prompt-runner and source-inventory in P6](TICKET-0155-prompt-runner-and-source-inventory-in-p6.md) item 6 alike.

1. **A bare `bash` on Windows is never WSL's**: when `task.shell` is `bash` or `bash.exe` without a directory, the Tools take the first `bash.exe` on the `PATH`, leaving out those under the Windows directory and in `Microsoft\WindowsApps`, which are WSL's. If there is none, they take `bin\bash.exe` of the Git installation whose `git.exe` is on the `PATH`, since Git for Windows may put only its `cmd` directory there.
2. **Everything else stays as given**: a `task.shell` with a path is used as it is, WSL's bash included, and so is any other shell. Nothing changes on Linux and macOS.
3. **No bash found**: the shell counts as one that cannot be started, as before, with a message that names the way out: install Git for Windows or set `task.shell` to a `bash.exe`. In `at-prompt-runner` the Run is `aborted` and costs no attempt; in `at-task` the command of a Set or Loop is a Failed Run.

## History

- 2026-12-29T11:51:32.744375798Z r1 agent:meta ticket create content — created
- 2026-12-29T11:51:52.624789814Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-29T11:51:54.270109913Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
