---
id: TICKET-01MB0FH93TA6ECR3C9RH7B41X9
handle: TICKET-0176
type: ticket
title: An input that changes during its Task's Preflight
status: open
revision: 1
created: 2026-12-29T08:44:10.238738816Z
updated: 2026-12-29T08:44:10.238738816Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
---
# An input that changes during its Task's Preflight

## Question

Charted from I2 and I7 of the Impact handling proposal in T-0133; to be decided in Detail P7, since headless loops and Parallel Mode make it likelier. The [P5b review](../../architecture/roadmap/reviews/phase-5b-review.md) (finding 13) left this race to that charting. Inputs, not truth: the proposal's [I2](../../architecture/impact-handling/I2-relationship-graph.md) and [I7](../../architecture/impact-handling/I7-orchestration-and-hardening.md).

`at-task finish` of a Preflight Run pins every input Document and ticket at the revision it has at that moment ([Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md)). If one changes between the Preflight reading it and `finish`, the Pin records a revision nobody checked, and the Task counts as valid. Decide:

1. How does `finish` learn which revisions the Preflight read: observed when the Prompt is rendered or at `start`, or named by the Agent?
2. What happens when an input, or the set of an input glob's matches, changed since: refuse `finish`, end with a stale Pin, or pin the older revision so that the next `start` finds it stale? The changes of the Task's own Runs stay exempt ([A Task's own writes and its Preflight Pin](TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md)); new matches they create are [A new glob match created by a Task's own Run](TICKET-0161-a-new-glob-match-created-by-a-task-s-own.md).
3. Does the same hold between the approval or rendering and the start of the Execute Run, and at that Run's `finish`: is work done against an input that changed meanwhile recorded, and sent to rework or review?
4. Which window stays open knowingly, since no transaction spans the stores and hand edits?

## History

- 2026-12-29T08:44:10.185681879Z r1 agent:meta ticket create content — created
