---
id: TICKET-01M8EGSPYGNF3VWYN0NRYBTAX0
handle: TICKET-0067
type: ticket
title: Dropping unmarked History lines
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYBCWJQSRCRRSXHQBSS
    rel: depends-on
    handle: TICKET-0041
  - id: TICKET-01M8EGSPYBCWJQSRCRRSXHQBSS
    rel: amends
    handle: TICKET-0041
kind: grilling
gist: the transitional reading of unmarked History lines goes in P2 (T-0019, before
  the P2 review); only markers count; old Histories are not migrated, so a reworked
  old Task counts from its first marked start.
resolved: 2026-11-27T12:48:31.617150900Z
---
# Dropping unmarked History lines

## Question

Detailing T-0019: [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md) item 12 lets History lines without a state-change marker count by their text (`started`, `finished`, `failed run:`) before a Task's first marked line, as a transitional rule to remove before P3's first end-to-end check once no open Task relies on it. Open: when to remove it, what happens to the done Tasks whose History holds only such lines, whether the P2 review covers it, which tests change, and what the Task's output is.

## Resolution

Decided by the human while detailing P2 Task T-0019. Amends [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md) (item 12). No new term, no ADR.

1. **Now, in P2**: the condition of 041 item 12 is met. The Tasks with unmarked start or finish lines (T-0001 to T-0006, T-0011 to T-0013, T-0017, T-0018) are all `done`, and the open Tasks (T-0008, T-0009, T-0010) have never started. T-0019 is a regular P2 Task, and T-0010 (P2 review) depends on it.
2. **Only markers count**: `domain.History.changes` reads only marked lines. An unmarked line is a `log` or `update` line wherever it stands. `firstStart`, `finishedOnce` and `lastRunFailed` keep their meaning and read only markers.
3. **Old Histories stay as they are**: no migration and no hand edit, because the History is append-only ([Task model](TICKET-0007-task-model.md), as with [Fixed-width timestamps](TICKET-0036-fixed-width-timestamps.md)). For the done Tasks above, `finishedOnce` becomes false and `firstStart` becomes empty, or the later marked start for T-0006 and T-0018. If such a Task is reworked or redone, its first marked start is the reference point for its outputs.
4. **Tests**: `HistoryTest.unmarkedLinesCountByTheirTextOnlyBeforeTheFirstMarkedLine` is inverted: unmarked `started`, `finished` and `failed run:` lines give no start, finish or failed Run. `theLastRunFailedWhenNoStartFollowsTheLastFailedRun` is written with markers. Hand-written History fixtures with unmarked lines in other tests are converted to markers.
5. **Docs**: the tools guide (`tools/CLAUDE.md`) no longer mentions the rule, and `History`'s Javadoc no longer announces its removal. `CONTEXT.md` already defines the History by its markers alone. REVIEW-0013 stays as it is.
6. **Output**: `tools/CLAUDE.md` only; source files are not outputs.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/067-dropping-unmarked-history-lines.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.617150900Z r1 agent:author — imported
