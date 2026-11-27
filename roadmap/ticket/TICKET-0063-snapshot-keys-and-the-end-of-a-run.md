---
id: TICKET-01M8EGSPYF98WYD4CTVWCQ1RK5
handle: TICKET-0063
type: ticket
title: Snapshot keys and the end of a Run
status: resolved
revision: 1
created: 2026-11-27T12:48:31.695019700Z
updated: 2026-11-27T12:48:31.695019700Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: depends-on
    handle: TICKET-0013
  - id: TICKET-01M8EGSPY92CXVXM25RH1WJZ7X
    rel: depends-on
    handle: TICKET-0039
  - id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
    rel: amends
    handle: TICKET-0013
  - id: TICKET-01M8EGSPY92CXVXM25RH1WJZ7X
    rel: amends
    handle: TICKET-0039
kind: grilling
gist: the `enrich` snapshot also serves P3's retry diff, so none is overwritten; `run`
  exists only while a Task is in progress and every end of a Run removes it; without
  `--run` the key is the Handle plus the start instant; the ending History line names
  its Run; snapshots stay.
resolved: 2026-11-27T12:48:31.617150900Z
---
# Snapshot keys and the end of a Run

## Question

Detailing T-0020. `start` copies each `enrich` target to `runs/<key>/before/<Handle>.md`, the key being the `--run` given, else the Task's `run` field, else its Handle (`Transitions.before`). `run` is removed only by `release` and by a `start` without `--run`; a Failed Run, a Blocker on a running Task and a successful `finish` keep it. So after a Failed Run, a `start` without `--run` writes into the previous Run's folder and overwrites the snapshot taken before that Run with the state after it, and every manual `start` of a Task shares the folder of its Handle. [Refinements to handing Document reads to at-doc](TICKET-0039-refinements-to-handing-document-reads-to.md) (item 4) calls the snapshot "a copy for people; no Tool reads it back", while [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md) (item 10) plans the next attempt's Prompt to get the diff between snapshot and current state. What is the snapshot for, when does `run` end, which key does `start` use, and do old snapshots stay?

## Resolution

Grilled with the human on 2026-11-19. Amends [Recovering from aborted Runs](TICKET-0013-recovering-from-aborted-runs.md) (item 10: the snapshot's folder) and [Refinements to handing Document reads to at-doc](TICKET-0039-refinements-to-handing-document-reads-to.md) (item 4: the snapshot's purpose). No new term, no ADR.

1. **Purpose**: the snapshot serves people and the retry diff of 013 item 10, which prompt-runner builds in P3. Every Run's snapshot therefore survives: no `start` writes into an earlier Run's folder.
2. **`run` lives only while the Task is `in-progress`**: set by `start --run`, removed whenever the Run ends — a successful `finish`, a Failed Run, a Blocker raised on a running Task, `release` (and so `recover` and `redo`). The schema's description of `run` says so.
3. **Key**: `start --run R` writes to `runs/R/before/`. Without `--run`, the key is the Handle plus the `started` instant `start` records, without `-` and `:` (e.g. `T-0020-20261119T141500.123456789Z`): unique per start, sorted by time, valid as a Windows file name, and found again from the History's "started" line. The generated key is not written into `run`, which stays the prompt-runner Run, so `release --run` keeps its check. The key never comes from the `run` field.
4. **History**: the line of a transition that ends a Run ("finished", "failed run", "blocker raised", "released") names the Run it ends: the History takes the `run` after the transition, else the one before it.
5. **Old snapshots stay**: `at-task` never deletes in `runs/`. Retention of Run records is decided for the whole folder with prompt-runner in P3.
6. **Building it**: T-0020, detailed with these items.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/063-snapshot-keys-and-the-end-of-a-run.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
