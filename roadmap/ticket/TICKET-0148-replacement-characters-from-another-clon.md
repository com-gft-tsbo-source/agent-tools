---
id: TICKET-01M9CX02P4E3P1V86QBE014YGF
handle: TICKET-0148
type: ticket
title: Replacement characters from another clone
status: resolved
revision: 3
created: 2026-12-09T07:58:56.225616200Z
updated: 2026-12-10T11:12:42.705353572Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: errand
driver: human
gist: Arguments decoded under LC_ALL=C lost every non-ASCII byte to U+FFFD; the launcher
  now runs a Linux JVM under C.UTF-8, the Launcher refuses an argument holding U+FFFD
  (exit 2), and the damaged lines were repaired in place.
resolved: 2026-12-10T11:12:42.695864768Z
---
# Replacement characters from another clone

## Question

In tickets and Tasks written from another clone, a middle dot (·) or an em dash (—) became U+FFFD, among them the resolved decision texts of [Stages and Dialogues in the one value](TICKET-0142-stages-and-dialogues-in-the-one-value.md) item 4 and [Detailing the Quality-check Stage](TICKET-0145-detailing-the-quality-check-stage.md) item 3 ([P5 review](../../architecture/roadmap/reviews/phase-5-review.md) finding 16). The Tools store both characters correctly on this machine. Find out on that machine how they were lost (the terminal's or the launcher's encoding, the JVM's default charset, a body passed inline), and whether and how the damaged lines are repaired, given that a resolved ticket is frozen. Done by the human on that machine; expected before P6 is detailed.

## Resolution

1. **The cause**: the clone is a Linux machine whose login shell exports `LC_ALL=C`. The JVM then decodes its command-line arguments as ASCII (`sun.jnu.encoding = ANSI_X3.4-1968`), and every byte of a non-ASCII character becomes one U+FFFD before `main` sees it: a `·` (2 bytes) two, a `—` (3 bytes) three. Only text passed inline as an argument was hit (`log`, `finish`, `ticket log`, `--resolution`); a body from a file is read as UTF-8. The launcher's `-Dstdout.encoding`/`-Dstderr.encoding` cover the output only, and `-Dsun.jnu.encoding=UTF-8` does not change how the arguments are decoded.
2. **The launcher**: `bin/launcher.sh` sets `LC_ALL=C.UTF-8` on Linux when `locale charmap` is not UTF-8, so the JVM decodes the arguments as UTF-8. Linux only, since there `C.UTF-8` always exists; a Windows JVM does not read `LC_ALL`.
3. **The guard**: `Launcher.launch` refuses every invocation one of whose arguments holds U+FFFD (exit 2, naming the argument positions, `sun.jnu.encoding` and the remedy: a UTF-8 locale or the text in a file). No Tool stores damaged text silently, whatever the machine. A text that must carry U+FFFD itself goes through a file.
4. **The repair**: the damaged lines are repaired in place, by hand, byte for byte: three U+FFFD become `—`, two become `·` (the status · Stage display of `ReadModel` and the `[decision] — …` round lines; no run had another length). Repaired: [Stages and Dialogues in the one value](TICKET-0142-stages-and-dialogues-in-the-one-value.md) item 4, [Detailing the Quality-check Stage](TICKET-0145-detailing-the-quality-check-stage.md) item 3, the History of [Sources after create](TICKET-0102-sources-after-create.md), and the Histories of T-0099, T-0101 and T-0102. Nothing else in the files changed: no revision, no History line, no `updated`.
5. **A frozen ticket and an encoding repair**: restoring the bytes a Tool was given is no change of the decision, so it needs no amending ticket. A decided ticket may take such a repair by hand when its text is unambiguous, recorded in the ticket that finds it, as here. Its Pins stay valid: a ticket's Preflight Pin goes stale only through a `content` line of its History, which the repair does not write.
6. **Left as they are**: the U+FFFD quoted as evidence in the [P5 review](../../architecture/roadmap/reviews/phase-5-review.md), the [P5b review](../../architecture/roadmap/reviews/phase-5b-review.md), the [P5b baseline](../../architecture/roadmap/reviews/phase-5b-baseline.md) and REVIEW-0115. Code writes U+FFFD as the escape `\uFFFD`; the raw character in `common`'s `Functions.java` (the template engine's replacement output) predates this ticket.
7. **On that machine**: `~/.bash_profile` now exports `LC_ALL=C.UTF-8` and `LC_CTYPE=C.UTF-8`. Detailing P6 (T-0110) no longer waits for this ticket.

## History

- 2026-12-09T07:58:56.152439300Z r1 agent:meta ticket create content — created
- 2026-12-10T11:12:41.457232454Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-10T11:12:42.699241173Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
