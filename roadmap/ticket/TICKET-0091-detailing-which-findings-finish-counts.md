---
id: TICKET-01M8EGSPYG94A2ECZ4Z4DGZFFT
handle: TICKET-0091
type: ticket
title: Detailing which Findings finish counts
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: depends-on
    handle: TICKET-0083
  - id: TICKET-01M8EGSPYBCWJQSRCRRSXHQBSS
    rel: amends
    handle: TICKET-0041
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: amends
    handle: TICKET-0083
kind: grilling
gist: 'T-0054: `finish` counts the draft Findings whose file changed since the start
  of the current round (the first start after the last successful `finish`) plus the
  approved ones, so a draft written between rounds is not approved; older drafts are
  neither approved nor reported; the other outputs keep 041''s rule.'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Detailing which Findings finish counts

## Question

Detailing T-0054, which builds item 12 of [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md): `finish` approves only the draft Findings that derive from the Task and changed since the later of its first start and its last successful `finish`, plus the approved ones. Today `Transitions.finish` counts, until the first successful `finish`, the draft Findings whose file changed after the first start (`History.firstStart`), and afterwards every draft (`History.finishedOnce`); the other outputs follow [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md) with the same two points. Open: where the window starts, what "changed" is measured by, what happens to drafts outside it, which outputs it applies to, the violation message, the tests and the outputs.

## Resolution

Grilled with the human on 2026-11-25. Amends [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md) (item 12: the window starts at the start of the current round) and [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md) (which Findings count). No new term, no ADR.

1. **The window starts at the start of the current round**: the first start after the last successful `finish`, or the first start when the Task never finished. A draft written between rounds, while the Task is `in-review`, `done` or `open` after a rework or `redo` (such as a human's `supersede` successor, which copies the refs), does not count. Item 12 of 083 named the later of the first start and the last successful `finish`; that would count such a draft and approve it, while 083 accepts only a draft written during the Run. Failed Runs within a round do not move the start, as today. The point comes from the History's marked lines, like `firstStart` and `finishedOnce`.
2. **"Changed" is the file's mtime**, strictly after the round's start, as for `path` outputs. A Finding carries no write timestamp, and nothing records its revision at `finish`.
3. **Drafts outside the window** are neither counted nor approved nor reported; `finish` stays silent about them. A field in the response listing them was rejected: it changes the contract for a case the finish summary and `at-doc list` already show.
4. **Findings only**: `path`, `enrich` and other `type` outputs keep 041's rule, produced since the first start until the first successful `finish`, afterwards only existing. Only Findings are approved by `finish`.
5. **Approved Findings always count**, so a later round needs no new Finding when the Task already has an approved one. The violation appears only when no approved Finding and no draft in the window exists, and names the start that applies: `No finding Document written since the first start has a derives-from reference to T-…` in the first round, `… since the start of this round …` once the Task has finished before.
6. **Built as**: a pure `History.roundStart(body)` (empty when the Task never started) in task `domain`, used by `Transitions.checkOutput` for `finding` outputs, while the other outputs keep the current `since`.
7. **Tests**: `HistoryTest` for `roundStart`: never started, never finished (the first start, failed Runs not moving it), finished then started again, several rounds. `TaskCliTest.Findings` through CliHarness, the mtimes set by hand since the clock is fixed: after a review rework a draft dated before the new round's start stays `draft` and does not count, while a new draft is approved; a draft written between the finish and the next start (a `supersede` successor) is not approved; a rework round without a new draft finishes on the approved Findings of round 1; the violation text names the start of this round once the Task has finished before.
8. **Outputs** of T-0054, by `path`: `Transitions.java`, `History.java`, `TaskCliTest.java`, `HistoryTest.java` and `tools/CLAUDE.md` (the sentence on what `finish` checks).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/091-detailing-which-findings-finish-counts.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
