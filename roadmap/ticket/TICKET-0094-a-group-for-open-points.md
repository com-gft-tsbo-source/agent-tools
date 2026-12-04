---
id: TICKET-01M8EGSPYGVMVSNAJQ745XZ0J7
handle: TICKET-0094
type: ticket
title: A Group for open points
status: resolved
revision: 3
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-12-04T09:36:00.859935300Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'A Group for open points: no new mechanism; a disabled Group, by convention
  `backlog`, kept last by reorder; lint warns on a depends-on into a disabled Group;
  Backlog in CONTEXT.md.'
resolved: 2026-12-04T09:36:00.845674300Z
---
# A Group for open points

## Question

Raised by the human while detailing T-0038 ([Shared pieces for the roadmap store](TICKET-0093-shared-pieces-for-the-roadmap-store.md) item 13): a Group that collects open points, is always the last Group in Planned Order, and whose Tasks `at-task next` never offers, so that no Agent ever works on them until the human moves them into a phase.

Today half of it exists: a disabled Group (`at-task group disable`) keeps its Tasks out of `next` and `ready`. Missing are a Group that stays last when later Groups are created, and a term for it.

To settle:
- Is it a flag on any Group, or one built-in Group with a fixed position?
- How does `create` and `reorder` keep it last?
- Do `list`, `progress` and `graph` show it apart?
- How does a point move out of it into a phase Group?
- Can a Task of a phase depend on a Task in it?
- Is it in `CONTEXT.md`, and under which name?

## Resolution

Decided with the human on 2026-12-04 while detailing P3b (T-0079), see [Tools first: renumbering the phases after P3](TICKET-0138-tools-first-renumbering-the-phases-after.md); built in P4.

1. No built-in Group and no flag: the Backlog is a disabled Group, by convention with the key `backlog`, created by the human and kept last with `at-task group reorder`.
2. A point moves out of it with `at-task update --group <phase>`.
3. A Task of an enabled Group may not depend on a Task of a disabled Group: `at-task lint` warns about such a `depends-on`.
4. `list`, `progress` and `graph` show it as any disabled Group.
5. `CONTEXT.md` gets the term Backlog.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/094-a-group-for-open-points.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
- 2026-12-04T09:35:59.942566200Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-04T09:36:00.859935300Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
