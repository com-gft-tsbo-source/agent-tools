---
id: TICKET-01M9FY6HF3BG8VXGN98P3HYYZZ
handle: TICKET-0154
type: ticket
title: Non-ASCII arguments on Windows
status: open
revision: 1
created: 2026-12-10T12:17:39.839735600Z
updated: 2026-12-10T12:17:39.839735600Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# Non-ASCII arguments on Windows

## Question

On Windows the JVM decodes its command-line arguments in the ANSI code page (sun.jnu.encoding = Cp1252), not in UTF-8. A middle dot or an em dash survives, since Cp1252 has both, but any character outside it (an arrow, a check mark, most non-Latin text) silently becomes '?' before main sees it: tested on 2026-12-10 with --filter on at-task. The guard of [Replacement characters from another clone](TICKET-0148-replacement-characters-from-another-clon.md) item 3 catches only U+FFFD, and bin/launcher.sh sets a UTF-8 locale on Linux only, so text passed inline to log, finish, consult, ticket log or --resolution can be stored damaged without notice. How do the Tools keep inline arguments intact on Windows, or refuse them: the system-wide UTF-8 code page as a documented prerequisite, the launcher under Git Bash refusing or redirecting non-ASCII arguments, reading the command line as UTF-16 by another way, or text through files only? Which phase takes it, given that the prompt-runner of P6 passes text to the Tools headless?

## History

- 2026-12-10T12:17:39.768905000Z r1 agent:meta ticket create content — created
