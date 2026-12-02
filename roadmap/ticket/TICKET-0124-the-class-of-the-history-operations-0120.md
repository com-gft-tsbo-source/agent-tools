---
id: TICKET-01M8VA9EMYT3VP2V8Q7FQGCX7D
handle: TICKET-0124
type: ticket
title: The class of the History operations 0120 leaves open
status: resolved
revision: 3
created: 2026-12-02T12:04:55.095168200Z
updated: 2026-12-02T12:05:01.133693900Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
kind: grilling
gist: 'History classes for the operations 0120 leaves open: status-only ones (cancel,
  move, blocker resolve, review request, release, recover, expire, fail, redo, expand,
  reach) are lifecycle; create, the updates, Set produce and snapshot, import, rule-out
  and withdraw are content.'
resolved: 2026-12-02T12:05:01.126944600Z
---
# The class of the History operations 0120 leaves open

## Question

Raised while detailing T-0067. [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 6 gives the class `content | lifecycle` for some operations only. `task` and `roadmap` write History for more: `cancel`, `move`, `blocker resolve`, `review request`, `release`, `recover`, an expired Lease, a Failed Run, `redo`, Set and Loop production, expansion and snapshots, Map `create` and `update`, `ticket update`, `rule-out`, `ticket withdraw`, `reach` and `import-batch`. Which class does each get?

## Resolution

Grilled with the human on 2026-12-02 while detailing T-0067 (a Task, so the session is not recorded). Amends [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 6 by filling its gap; the classes it names stay. The rule is item 4's: a mere status change is no change, while what changes a precondition or decides a ticket's outcome is.

1. **lifecycle**: `cancel`, `move`, `blocker resolve`, `review request`, `release`, `recover`, an expired Lease (`expire`), a Failed Run at finish (`fail`), `redo`, a Loop expansion (`expand`), a failed Set production or Loop expansion, and `reach`.
2. **content**: `create` (Tasks, Loop instances, Maps and tickets), Map `update`, `ticket update`, a produced Set (`produce`) and an appended Set snapshot (`snapshot`), since they change what a Set holds and its Instances read; `import`; and `rule-out` and `ticket withdraw`, since they decide a ticket's outcome as `ticket resolve` does, so a Pin on an `awaits` ticket goes stale.
3. Operations added later mark themselves by the same rule.

## History

- 2026-12-02T12:04:55.036618800Z r1 agent:meta — created
- 2026-12-02T12:05:00.071500000Z r2 agent:meta [open → claimed] — claimed
- 2026-12-02T12:05:01.130146800Z r3 agent:meta [claimed → resolved] — resolved
