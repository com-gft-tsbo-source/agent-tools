---
id: 094
title: A Group for open points
labels: [wayfinder:grilling]
status: open
assignee: Thomas Brunko
blocked_by: []
---

## Question

Raised by the human while detailing T-0038 ([Shared pieces for the roadmap store](093-shared-pieces-for-the-roadmap-store.md) item 13): a Group that collects open points, is always the last Group in Planned Order, and whose Tasks `at-task next` never offers, so that no Agent ever works on them until the human moves them into a phase.

Today half of it exists: a disabled Group (`at-task group disable`) keeps its Tasks out of `next` and `ready`. Missing are a Group that stays last when later Groups are created, and a term for it.

To settle:
- Is it a flag on any Group, or one built-in Group with a fixed position?
- How does `create` and `reorder` keep it last?
- Do `list`, `progress` and `graph` show it apart?
- How does a point move out of it into a phase Group?
- Can a Task of a phase depend on a Task in it?
- Is it in `CONTEXT.md`, and under which name?
