---
id: TICKET-01M8EGSPY47ARF8XA71S2ZFN8F
handle: TICKET-0013
type: ticket
title: Recovering from aborted Runs
status: resolved
revision: 1
created: 2026-11-27T12:48:31.684018300Z
updated: 2026-11-27T12:48:31.684018300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
kind: grilling
gist: '`release` by prompt-runner; aborted vs failed Runs; attempts limit → auto-Blocker;
  Lease-based stale detection; exit 14 busy; overlapping outputs (shared Document
  or globs) never run in parallel, `ready` returns a conflict-free set; `enrich` outputs
  with snapshots for retries.'
resolved: 2026-11-27T12:48:31.603961400Z
---
# Recovering from aborted Runs

## Question

The [Task model](TICKET-0007-task-model.md) has no transition for a Run that ends abnormally (credits exhausted, timeout, crash, Ctrl-C), so the Task would stay `in-progress` forever. Which transition returns such a Task to `open` (e.g. `at-task release`), and who calls it (prompt-runner on abnormal exit, the Orchestrator, the human)? Is there an attempts counter and a limit that raises a Blocker? How is a stale `in-progress` Task detected when nobody called `release` (e.g. the machine went down)? What happens to partial outputs of the aborted Run, and how does this fit the Orchestrator's "retry once or raise a Blocker" judgement call ([Prompt inventory](TICKET-0009-prompt-inventory.md))?

## Resolution

> Amended by [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md): new Run outcome `consult`: the Run ended with `at-task consult`; released without counting an attempt.

> Amended by [Snapshot keys and the end of a Run](TICKET-0063-snapshot-keys-and-the-end-of-a-run.md): the snapshot of item 10 goes to `runs/<Run>/before/` only with `start --run`; without it the key is the Handle plus the start instant. No `start` overwrites an earlier Run's snapshot, `run` is removed whenever a Run ends, and old snapshots stay.

> Amended by [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md): no record of the files changed during a Run (item 6) and no "undeclared write" warning (item 7): changes outside the outputs are normal. Two Tasks overlap if they name the same `path` or Document (item 8).

Terms added to `CONTEXT.md`: Aborted Run, Failed Run, Lease.

1. **Release**: `at-task release <Task> --run <Run> --reason <…>` moves `in-progress` → `open`, clears `run`, writes a History entry. Called by prompt-runner whenever a Run ends without the Agent calling `finish` or `blocker.add`; also usable by humans. **Not** an Agent Command (Agents raise Blockers instead of giving up).
2. **Run outcome** (in the Run record): `finished | blocked | aborted | failed`.
   - `aborted` — cause outside the Task (credits/usage limit, Ctrl-C, machine down, expired Lease): released, attempt **not** counted. Credits/usage limit additionally stop the loop with exit 13.
   - `failed` — cause in the Task/Agent (time limit, turn limit, `is_error`, ended without `finish`/`blocker.add`): released, attempt counted.
3. **Attempts**: Task field `attempts`, raised only by `failed` Runs. Above a configurable limit (default 2) `release` raises a Blocker automatically ("failed N times", refs to the last Run records). The retry decision is a Tool rule; the Orchestrator only writes the **diagnosis** into that Blocker (amends [Prompt inventory](TICKET-0009-prompt-inventory.md)).
4. **Lease**: `start` records `lease-until` (Run time limit + margin). `next`, `ready` and `start` first release Tasks with an expired Lease as `aborted` ("lease expired" in History). `at-task recover` (human command) lists and releases stale Tasks explicitly. No daemon needed.
5. **Busy**: in sequential mode, while a Task is `in-progress` with a valid Lease, `next` returns nothing with **exit 14 "busy"** (amends [CLI conventions](TICKET-0005-cli-conventions.md); 10–19 = stopped normally).
6. **Partial outputs** stay (no git, no rollback). prompt-runner lists the files changed during the Run in the Run record; the next attempt's Prompt gets a section "previous attempt ended as `<outcome>`; partial outputs: …; latest log entries: …". New partial `_partials/progress-logging` asks Agents to record progress with `at-task log`.
7. **Attribution in Parallel Mode**: Documents are attributed via their frontmatter (`author` + `run`); source changes count only inside the Task's own output globs (changes elsewhere → "undeclared write" warning in the Run record).
8. **Output overlap** (amends [Task model](TICKET-0007-task-model.md)): two Tasks overlap if they write the same Document or their output globs overlap — conservatively, when the fixed prefix of one glob (before the first wildcard) is a prefix of the other's. **Overlapping Tasks never run at the same time.** A Task overlapping an `in-progress` Task is temporarily not ready. `ready` walks the Ready Tasks in Planned Order and returns only a set that is conflict-free among itself and with everything running; skipped Tasks stay ready. `next --claim` applies the same check.
9. **Enriching outputs**: an output is either `{type: …}` (creates a Document) or `{id: …, mode: enrich}` (extends an existing **draft** Document). `finish` checks that its `revision` increased since `start` and that its `refs` include `derives-from` this Task (a Document may derive from several Tasks). `create` rejects an `enrich` output pointing at an approved Document (exit 5). An enriched Document goes to review only via a separate Review Task (planned by the Meta-Agent) depending on all contributing Tasks; `at-doc` never changes status by itself. Considered and rejected by the human: per-Task sections inside a shared Document, and parallel section contributions (`at-doc contribute`).
10. **Retrying an enriching Task**: `start` snapshots every `enrich` target into the Run record (`runs/<Run>/before/…`); after `aborted`/`failed`, the next attempt's Prompt gets the diff between snapshot and current state. No automatic rollback.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/013-recovering-from-aborted-runs.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.603961400Z r1 agent:author — imported
