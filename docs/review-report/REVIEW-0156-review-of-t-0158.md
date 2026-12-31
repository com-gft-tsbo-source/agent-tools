---
id: REVIEW-01MB4KN9YFZT45JVK452R615DA
handle: REVIEW-0156
type: review-report
title: Review of T-0158
status: review
revision: 3
content-revision: 2
created: 2026-12-30T23:13:14.196088415Z
updated: 2026-12-30T23:13:32.060255321Z
author: agent:reviewer
refs:
  - id: T-01MB46T7DYCP3GEV28P3DKR9P6
    rel: reviews
    handle: T-0158
    revision: 7
verdict: approved
submitted:
  by: agent:reviewer
  at: 2026-12-30T23:13:32.059941597Z
  revision: 3
---
# Review of T-0158

## Summary

Approved: `start` records the inputs, a Preflight pins that record, an Execute Run's `finish` names what changed since, and own new matches join the Pin, as TICKET-0176, TICKET-0161 and TICKET-0199 decide.

Checked: the whole uncommitted change (code, contract, `types/task.schema.json`, `CONTEXT.md`, `tools/CLAUDE.md`, `architecture/README.md`, TICKET-0199) against the description, C1 to C7 and the inputs; every test the description names exists in `InputsAtStartCliTest`.

Tests: a full `mvn verify`, green, 2345 tests, 0 failures, 1 skipped; `at-task lint` and `at-roadmap lint` without issues. By hand in scratch Workspaces with `dist/bin`: the record is gone after `consult` and `cancel` too, a foreign match also named by `refine` stays a new match, the `--format md` output of `start` and `finish`, and `at-migrate` on a legacy Task (finding 1).

## Findings

None of them blocks the Task.

1. **low, a side effect on `at-migrate preflight-pins`** (`PreflightPins.java:322`, `MigratePreflightPins.java:136`): the new rule for own matches also applies under policy `v1` (C7), but `LegacyStaleCheck` still counts such a match as new. An open legacy Task whose own Run created a ticket that its input glob matches is therefore refused by the migration ("the verdicts differ outside a conservative case: before stale: new match TICKET-0002, after valid", exit 5; reproduced), and `next` and `start` refuse it as long as it has `preflight-pin`. It fails safely and is reported, and this Workspace has no legacy Task left. If another Workspace still has to be migrated, treat this difference as a documented case; otherwise it goes when `at-migrate` is dropped.
2. **low, an avoidable second Preflight** (`PreflightPins.java:92`, `:97`): `refined` works out what an input no longer selects from the state now. When a target vanished before the `refine` that removes its input, it stays in the record: `finish` reports it as gone and writes no Preflight Validation Record, although the Task no longer reads it (reproduced). The result is one more Preflight, never a missed change.
3. **style** (`tools/task/src/main/resources/openapi.yaml:451`): the line on `finish` was not wrapped again and is far longer than its neighbours.
4. **wording** (`CONTEXT.md`, Preflight Pin): "under the comparison rules `v2` a Document's change likewise" now follows the clause on vanished matches, so "likewise" no longer points at the own-Run rule it belongs to.

## Requested changes

None.

## History

- 2026-12-30T23:13:14.136295508Z r1 agent:reviewer create content — created
- 2026-12-30T23:13:30.728483416Z r2 agent:reviewer revise content — revised
- 2026-12-30T23:13:32.060255321Z r3 agent:reviewer [draft → review] submit lifecycle — submitted
