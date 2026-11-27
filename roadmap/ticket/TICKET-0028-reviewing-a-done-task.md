---
id: TICKET-01M8EGSPY7EFJV62TTRXXYNXMN
handle: TICKET-0028
type: ticket
title: Reviewing a done Task
status: resolved
revision: 1
created: 2026-11-27T12:48:31.687099000Z
updated: 2026-11-27T12:48:31.687099000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
kind: grilling
gist: human command `at-task review request` puts a done Task (or one whose last Run
  failed only its output checks) in review without a Run; verdicts as after any review.
resolved: 2026-11-27T12:48:31.607972500Z
---
# Reviewing a done Task

## Question

A Task that finished with `review: none` goes straight to `done` ([Task model](TICKET-0007-task-model.md)). When it turns out it needs a review after all, there is no regular way to get it there:

- `redo` reopens it, but the next `finish` runs the output checks against the new Run, and they fail: the work was done before the Run started (`No file matching … changed since the Run started`). Each failure counts an attempt, and the attempts limit then raises a Blocker.
- Touching files to pass the checks would defeat them.

Found with P2 Task T-0002: it and T-0003–T-0007 were planned without `review`, so T-0002 finished as `done`. It now stands `open` with one failed attempt. The human wants to review it before it counts as done.

Direction from the human: **explicitly allow adding a review to a done Task.**

Open details:

- Command and verb, e.g. `at-task review request <task> --revision n [--reason]` (done → `in-review`). Is it a human command only, not an Agent Command?
- Does it need `review ≠ none` on the Task first (set with `update`), or does it take the kind of review itself (`--review human`) and record it?
- No Run and no output checks: the outputs of the original Run stand. What does the History record?
- Dependants: Tasks waiting on it keep waiting; what about dependants already started or done?
- Changes requested: back to `open` with `rework`+1 as after any review, so the rework Run's `finish` checks outputs again?
- Recovery of T-0002: is `review request` allowed on an `open` Task whose last Run failed only its output checks, or is T-0002 first set back to `done` some other way?

## Resolution

> Amended by [Outputs as a contract](TICKET-0041-outputs-as-a-contract.md): a Run after the Task's first successful `finish` only requires its outputs to exist (item 5).

Proposed by the agent, decided by the human. Amends [Task model](TICKET-0007-task-model.md) (a new transition). No new term, no ADR.

1. **`at-task review request <task> --revision n --review <human|agent|agent+human> [--reason]`**: puts the Task `in-review` and records the kind of review in its `review` field. A human command, not an Agent Command.
2. **No Run, no output checks**: the outputs of the Task's last Run stand. The History records "review requested" with the reason.
3. **Allowed on** a `done` Task, and on an `open` Task whose last Run failed only its output checks. The latter recovers a Task that was reopened with `redo` after its work was done. Any other state is refused (exit 5).
4. **Dependants**: Tasks waiting on it keep waiting until the review ends. Dependants already started or done stay as they are; `redo` reopens them if needed.
5. **Verdicts** as after any review (`review submit`): approved → `done`; changes requested → `open` with `rework`+1, and the next `finish` checks outputs in its new Run.
6. Built as its own Task in Group `p2`. T-0002 waits on it and is then put `in-review` with the new command.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/028-reviewing-a-done-task.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.607972500Z r1 agent:author — imported
