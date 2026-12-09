---
id: TICKET-01M9D419A2X2DXR1RZ3E3ECY9J
handle: TICKET-0150
type: ticket
title: The legacy Preflight Pin while P5b is built
status: resolved
revision: 3
created: 2026-12-09T10:01:55.822901600Z
updated: 2026-12-09T10:02:09.948158700Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: amends
    handle: TICKET-0149
kind: grilling
gist: preflight-pin stays in the Task schema as a legacy field only at-migrate reads
  (lint error, next/start refuse) until at-migrate is dropped; before at-migrate exists,
  at-task ignores it, so such a Task has no Validation Record and takes a Preflight
  again.
resolved: 2026-12-09T10:02:09.935171200Z
---
# The legacy Preflight Pin while P5b is built

## Question

When does the legacy field preflight-pin leave the Task schema, and how does at-task treat a Task that still has it between at-task's move to the new model and at-migrate?

## Resolution

Grilled with the human on 2026-12-09 in T-0112 (Detail P5b, its History holds the rounds). Amends [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md) item 14 only in when the legacy field leaves the schema and in how the Tool reads it while P5b is built; everything else of item 14 stays.

1. **The legacy field in the schema**: `preflight-pin` stays in `types/task.schema.json`, described as legacy, until the later phase that drops `at-migrate`; only `at-migrate` reads it. Once `at-migrate` exists, `lint` reports a Task that still has it as an error and `next` and `start` refuse such a Task (exit 5), both naming `at-migrate preflight-pins`, as item 14 decides. The field leaves the schema together with the Tool.
2. **While P5b is built**: once `at-task` keeps its Pin on the new model and before `at-migrate` exists, `at-task` no longer reads `preflight-pin`. A Task that has only that field has no Preflight Validation Record, so it counts as having no Pin and takes a Preflight again, the conservative case of item 15. So a Task whose Preflight still wrote the old field never waits for a Tool that is not built yet. The old stale check stays available as a class of its own until `at-migrate` takes it over.

## History

- 2026-12-09T10:01:55.718154700Z r1 agent:meta ticket create content — created
- 2026-12-09T10:01:57.040864400Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-09T10:02:09.941025100Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
