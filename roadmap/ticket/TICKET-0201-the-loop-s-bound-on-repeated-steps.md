---
id: TICKET-01MB4Q8CJYA7PW2XGM24ZRNGT5
handle: TICKET-0201
type: ticket
title: The loop's bound on repeated steps
status: resolved
revision: 3
created: 2026-12-31T00:16:05.217704043Z
updated: 2026-12-31T00:16:23.816316699Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB46QXSGKM3SG4DRXRH6327M
    rel: amends
    handle: TICKET-0197
kind: grilling
gist: 'The loop counts its steps itself: a ticket at most `attempts-limit` + 1 Runs,
  a step of a Task at most (`attempts-limit` + 1) x (`rework-limit` + 1) times per
  call, a step refused twice in a row stops it; exit 10'
resolved: 2026-12-31T00:16:23.807837125Z
decided-by: agent
---
# The loop's bound on repeated steps

## Question

[The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md) item 4 goes on after a failed Run because `at-task` counts the attempts. What ends the loop where nothing counts them: a ticket whose Run keeps failing, a Preflight that is due again each time, a step that is refused before a Run is held?

## Resolution

Decided by the Agent in the Preflight of T-0162 (its Clarifications C1 and C2 hold the questions); built in T-0162. Fills a gap in [The loop of at-prompt-runner](TICKET-0197-the-loop-of-at-prompt-runner.md) items 2 and 4.

1. **Repeated steps**: the loop counts how often it did each step in this call: a ticket, or a Task with its Stage or action (`approve`, `review`). It stops with exit 10 and names the step, without doing it again, when `next` hands out a ticket already run `task.attempts-limit` + 1 times, or a step of a Task already done (`task.attempts-limit` + 1) x (`task.rework-limit` + 1) times. That is the most `at-task` allows before it raises a Blocker, so it only ends what nothing else counts: `at-roadmap` counts no attempts, and a finished Preflight sets a Task's back to 0. A new call counts anew.
2. **Refused steps**: a step refused before a Run is held (the Task changed, its Prompt does not render) makes the loop ask `next` again. The same step refused again, with no other step done in between, stops it with exit 10 and the refusal as the reason.
3. **After the Run has started** a failure of the prompt-runner itself is an aborted Run and stops the loop at once, exit 10. An error of `next` ends the loop as an error, with its own exit code.

## History

- 2026-12-31T00:16:05.156807313Z r1 agent:coder ticket create content — created
- 2026-12-31T00:16:22.707355331Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-31T00:16:23.808251346Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
