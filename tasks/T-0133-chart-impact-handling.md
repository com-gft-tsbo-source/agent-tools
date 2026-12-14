---
id: T-01M9TANXTVGQ7VJWBFNJA731B3
handle: T-0133
type: task
title: Chart Impact handling
status: draft
revision: 1
created: 2026-12-14T13:08:11.246315400Z
updated: 2026-12-14T13:08:11.246315400Z
author: agent:meta
refs:
  - id: T-01M96HB4XP2YA1DXKEGVRKHMVS
    rel: depends-on
    handle: T-0110
group: p6
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: pins
    glob: roadmap/ticket/TICKET-0149-*.md
  - name: proposal
    glob: architecture/impact-handling/*.md
outputs:
  - path: roadmap/map/MAP-0001-roadmap-of-agent-tools.md
rework: 0
attempts: 0
blockers: []
---
Chart the fog patch 'Impact handling (proposal I1-I7)' of MAP-0001's 'Not yet specified', as [Detailing P6](roadmap/ticket/TICKET-0156-detailing-p6.md) (input `detailing`) item 3 decides and [Reference-native Preflight Pins](roadmap/ticket/TICKET-0149-reference-native-preflight-pins.md) (input `pins`) item 5 left it, after the acceptance of P5b: in one wayfinder session with the human (`/agent-tools-core:wayfinder MAP-0001`), turn the proposal's I1 to I7 (input `proposal`, input, not truth) into tickets on the Map and decide where they sit among the phases (a phase of their own, or folded into P7, P8 or later), so that Detail P7 knows. The point P5b parked goes with it: normalizing the remaining relation fields into refs, and a uniform Pin Context for the ordinary Pin. Update 'Not yet specified' to match through `at-roadmap`, and write a phase file only where the session decides a new phase. Change no code; create no Tasks.

## History

- 2026-12-14T13:08:11.193669000Z r1 agent:meta create content — created
