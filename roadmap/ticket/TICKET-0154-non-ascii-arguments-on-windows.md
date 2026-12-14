---
id: TICKET-01M9FY6HF3BG8VXGN98P3HYYZZ
handle: TICKET-0154
type: ticket
title: Non-ASCII arguments on Windows
status: resolved
revision: 3
created: 2026-12-10T12:17:39.839735600Z
updated: 2026-12-14T13:03:34.290441200Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'Non-ASCII arguments on Windows: the launcher hands the arguments to the JVM
  in a NUL-separated UTF-8 file named by an environment variable, and main reads them
  from there; built in P6.'
resolved: 2026-12-14T13:03:34.276012200Z
---
# Non-ASCII arguments on Windows

## Question

On Windows the JVM decodes its command-line arguments in the ANSI code page (sun.jnu.encoding = Cp1252), not in UTF-8. A middle dot or an em dash survives, since Cp1252 has both, but any character outside it (an arrow, a check mark, most non-Latin text) silently becomes '?' before main sees it: tested on 2026-12-10 with --filter on at-task. The guard of [Replacement characters from another clone](TICKET-0148-replacement-characters-from-another-clon.md) item 3 catches only U+FFFD, and bin/launcher.sh sets a UTF-8 locale on Linux only, so text passed inline to log, finish, consult, ticket log or --resolution can be stored damaged without notice. How do the Tools keep inline arguments intact on Windows, or refuse them: the system-wide UTF-8 code page as a documented prerequisite, the launcher under Git Bash refusing or redirecting non-ASCII arguments, reading the command line as UTF-16 by another way, or text through files only? Which phase takes it, given that the prompt-runner of P6 passes text to the Tools headless?

## Resolution

Decided with the human on 2026-12-14 in the Detailing of P6 (T-0110, its History holds the rounds); built in P6.

1. **The launcher hands the arguments over in a file.** `bin/launcher.sh`, which every `dist/bin` executable runs (from PowerShell too, through Git Bash), writes the arguments unchanged as UTF-8, each ended by a NUL, into a temporary file and names it to the JVM in an environment variable; `main` reads its arguments from that file instead of its `argv` when the variable is set, and the launcher removes the file when the JVM ends. In bash the arguments are still intact UTF-8; only the JVM's decoding in the ANSI code page damages them, so the hand-over is transparent and needs no new flag. It applies on every platform, so there is one path.
2. **Not chosen**: the system-wide UTF-8 code page as a documented prerequisite (a machine setting the Tools cannot check), refusing non-ASCII arguments, reading the command line as UTF-16 another way (native code), and text through files only (every text flag would change).
3. **The prompt-runner** calls the Tools through the same launchers, so the text it passes headless takes the same path; long texts may still go through `--body @<file>` or stdin.
4. **Test**: an end-to-end test sends an arrow, a check mark and CJK text through `at-task log` and reads them back intact; on Windows it runs through Git Bash. The guard of [Replacement characters from another clone](TICKET-0148-replacement-characters-from-another-clon.md) item 3 stays as it is.

## History

- 2026-12-10T12:17:39.768905000Z r1 agent:meta ticket create content — created
- 2026-12-14T13:03:33.130956200Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-14T13:03:34.282668000Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
