---
id: T-01MB46T7DYCP3GEV28P3DKR9P6
handle: T-0158
type: task
title: Inputs recorded at start
status: draft
revision: 1
created: 2026-12-30T19:28:43.969718970Z
updated: 2026-12-30T19:28:43.969718970Z
author: agent:meta
refs:
  - id: T-01MB46T3SS97SPHT6QSP9BJ14W
    rel: depends-on
    handle: T-0157
group: p7
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-7-orchestration-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0198-*.md
  - name: t0176
    glob: roadmap/ticket/TICKET-0176-*.md
  - name: t0161
    glob: roadmap/ticket/TICKET-0161-*.md
  - name: t0137
    glob: roadmap/ticket/TICKET-0137-*.md
  - name: t0149
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: t0160
    glob: roadmap/ticket/TICKET-0160-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build [TICKET-0176](roadmap/ticket/TICKET-0176-an-input-that-changes-during-its-task-s.md) (input `t0176`) and [TICKET-0161](roadmap/ticket/TICKET-0161-a-new-glob-match-created-by-a-task-s-own.md) (input `t0161`) on the Preflight Pin of [TICKET-0149](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md), [TICKET-0137](roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md) and [TICKET-0160](roadmap/ticket/TICKET-0160-a-history-for-at-doc-s-documents.md): `start` records the revisions of all inputs and the matches of the input globs; a Preflight's `finish` pins those; an Execute Run's `finish` names the inputs changed since its `start` in the History; a new match created by one of the Task's own Runs joins the Pin, a vanished one makes it stale.

Tests: an input changed by somebody else during the Preflight leads to a new Preflight at the next `start`, and `finish` still succeeds; changes and new matches of the own Run do not; a vanished match does; the Execute Run's History line names exactly the changed inputs; Tasks started before this change still finish.

## History

- 2026-12-30T19:28:43.923862356Z r1 agent:meta create content — created
