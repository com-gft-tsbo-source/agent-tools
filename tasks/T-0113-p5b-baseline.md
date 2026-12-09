---
id: T-01M9D445NW3J2D3RA7ZD0QBZK3
handle: T-0113
type: task
title: P5b baseline
status: draft
revision: 1
created: 2026-12-09T10:03:30.381517800Z
updated: 2026-12-09T10:03:30.381517800Z
author: agent:meta
refs:
  - id: T-01M9D2PW0FDXRCB5A0075CZJBX
    rel: depends-on
    handle: T-0112
group: p5b
role: reviewer
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5b-reference-native-preflight-pins.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0151-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: proposal
    glob: architecture/impact-handling/I0-reference-and-preflight-pinning.md
outputs:
  - path: architecture/roadmap/reviews/phase-5b-baseline.md
rework: 0
attempts: 0
blockers: []
---
Deliverable 1 of the phase file (input `phase`): the implementation baseline of P5b, before its first change, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down. Recheck the baseline of the proposal I0 (input `proposal`, its sections "Baseline to verify" and "Recheck against `70cad40`") against the current `main`: name the commit, and for each point say whether it still holds or what changed (`types/document.schema.json`, `types/task.schema.json`, `Pins.java`, `DocumentStore`'s ref handling, `PreflightPins.java`, `Preflight.java`, `ReadModel`, `Transitions`, the task contract, `PreflightPinCliTest`, `TicketWaitsCliTest`). Then record a reproducible pre-change test run: the commit, the command (`mvn -q -f <abs>/pom.xml verify` through the Bash tool, see CLAUDE.md), the JDK and Maven versions, the result and the number of tests per module (from `target/surefire-reports`), and the test methods of `PreflightPinCliTest` and `TicketWaitsCliTest` by name, which the later Tasks port one by one. Finally the Workspace inventory the migration starts from: the Tasks that carry `preflight-pin` with their status, the Tasks with a pending Quality check, and the Task and ticket files that contain U+FFFD.

Write it all into `architecture/roadmap/reviews/phase-5b-baseline.md`, which the P5b review cites for its 'Done when' item 8. Change no code; this Task builds nothing, so `mvn verify` is run only for the record.

## History

- 2026-12-09T10:03:30.337809900Z r1 agent:meta create content — created
