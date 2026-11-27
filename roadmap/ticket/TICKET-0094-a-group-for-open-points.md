---
id: TICKET-01M8EGSPYGVMVSNAJQ745XZ0J7
handle: TICKET-0094
type: ticket
title: A Group for open points
status: open
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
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

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/094-a-group-for-open-points.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
