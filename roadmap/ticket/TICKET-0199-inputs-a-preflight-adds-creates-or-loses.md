---
id: TICKET-01MB4JN34WEZ1MZPCJ1XY8201E
handle: TICKET-0199
type: ticket
title: Inputs a Preflight adds, creates or loses
status: resolved
revision: 3
created: 2026-12-30T22:55:38.656149248Z
updated: 2026-12-30T22:55:40.909879600Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01MB0FH93TA6ECR3C9RH7B41X9
    rel: amends
    handle: TICKET-0176
  - id: TICKET-01MAKSQVGSTN5QVAZKFEW2NC8P
    rel: amends
    handle: TICKET-0161
kind: grilling
gist: '`refine` records what it newly selects; an observed target gone at the Preflight''s
  `finish` leaves the Task without a Preflight Validation Record; an own match is
  one whose revision-1 History line carries an own Run'
resolved: 2026-12-30T22:55:40.904417165Z
decided-by: agent
---
# Inputs a Preflight adds, creates or loses

## Question

What does the Preflight's finish pin for an input that a refine added, for a target that is gone, and for a match one of the Task's own Runs created, none of which start observed as it is now? Left open by An input that changes during its Task's Preflight and A new glob match created by a Task's own Run.

## Resolution

Decided by the Agent in the Preflight of T-0158 (its Clarifications C3 to C5 hold the questions); built in T-0158. Fills gaps in [An input that changes during its Task's Preflight](TICKET-0176-an-input-that-changes-during-its-task-s.md) items 1 and 2 and in [A new glob match created by a Task's own Run](TICKET-0161-a-new-glob-match-created-by-a-task-s-own.md) item 1.

1. **An input added during the Preflight**: `refine` records what the changed `inputs` and `awaits` newly select, at its revision at that moment, beside what `start` observed, and drops the glob matches they no longer select. So a Preflight that adds an input needs no second one, and a change between `refine` and `finish` is still seen.
2. **A target that is gone**: when an observed target no longer exists at the Preflight's `finish`, or has an older revision than observed, `finish` succeeds, writes no Preflight Validation Record and names the target in its History line. The Task then has no Pin and takes a new Preflight. A match that still exists but left the glob keeps its Pin and is found as a vanished match.
3. **Created by an own Run**: a new match counts as created by one of the Task's own Runs when its first History line is the one of revision 1 and carries that `run`; the first line of a Document from before the History is not its creation. It joins the Pin at its current revision when every content change since is the Task's own, otherwise at revision 1, so that somebody else's change makes the Pin stale.
4. **Detail tickets**: one naming the Task that the Preflight's own Run created is pinned by its `finish`. One an Execute Run creates counts as new, as before, unless an input glob matches it.

## History

- 2026-12-30T22:55:38.607559550Z r1 agent:coder ticket create content — created
- 2026-12-30T22:55:39.768845962Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-30T22:55:40.904793110Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
