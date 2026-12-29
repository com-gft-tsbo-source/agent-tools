---
id: TICKET-01MB1SNWSJZB8N0S5SEVV2EE6Q
handle: TICKET-0194
type: ticket
title: Building and testing while working on a Task
status: resolved
revision: 3
created: 2026-12-29T21:00:41.654354109Z
updated: 2026-12-29T21:00:44.210166739Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: only the affected tests while working, the full `mvn verify` once at the end;
  none before the start when `main` is known to be green, and none for a text-only
  Task, once CI runs it on every PR and on `main`; the build gets faster by parallel
  tests and modules, each measured. Built in P6b, before `review-task`.
resolved: 2026-12-29T21:00:44.204023303Z
---
# Building and testing while working on a Task

## Question

A full mvn verify takes more than ten minutes, and a Task runs it at least twice. When does work on a Task need the full build, what may stand in for it, and how does the build get faster without losing a test?

## Resolution

Settled with the human on 2026-12-29, in a session of its own after T-0150. No new term, no ADR. It concerns the development of this repository, not the product. Built in P6b, before `review-task`.

1. **While working**, only the affected tests run: the changed module's, and those of the modules that use what changed; a change in `tools/common` affects every module. The full `mvn verify` runs once at the end, after the last change. In force now.
2. **Before starting a Task**, no full build when `main` is known to be green: CI passed on exactly the commit the branch starts from, or, while there is no CI run for it, a full `mvn verify` did. `mvn package -DskipTests` still runs, so that `dist/` is current. In force once CI exists.
3. **A Task that changes only text** needs no full build of its own: a Prompt needs `at-template lint` and the Prompt tests, a skill `scripts/skills/check.sh`, a Document, Task or ticket the `lint` of its Tool. An `openapi.yaml` is code, since the commands are derived from it. In force once CI exists, whose full build covers the rest.
4. **CI** runs the full `mvn verify` on every PR and on `main`, on Linux first; Windows may follow. It comes before the measurements of item 5, since items 2 and 3 rely on it.
5. **The build gets faster** by parallel test classes (surefire forks), parallel modules (`-T`) and faster JVM start-up, each measured on its own and kept only where it clearly helps. No test is dropped or skipped. Faster end-to-end tests are only proposed.

Rejected: one Task for both, since CI would wait for the measurements; a full build before every Task whatever is known of `main`.

## History

- 2026-12-29T21:00:41.601092059Z r1 agent:meta ticket create content — created
- 2026-12-29T21:00:42.901392708Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-29T21:00:44.204463248Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
