---
id: T-01M9D445NW3J2D3RA7ZD0QBZK3
handle: T-0113
type: task
title: P5b baseline
status: done
revision: 7
created: 2026-12-09T10:03:30.381517800Z
updated: 2026-12-09T13:30:20.874140400Z
author: agent:meta
refs:
  - id: T-01M9D2PW0FDXRCB5A0075CZJBX
    rel: depends-on
    handle: T-0112
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: input
    handle: TICKET-0151
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: input
    handle: TICKET-0149
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
    rel: detailed-by
    handle: TICKET-0151
    pins:
      preflight:
        revision: 3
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
preflight-validation:
  revision: 3
  policy: v1
---
Deliverable 1 of the phase file (input `phase`): the implementation baseline of P5b, before its first change, as [Detailing P5b](roadmap/ticket/TICKET-0151-detailing-p5b.md) (input `detailing`) pins down. Recheck the baseline of the proposal I0 (input `proposal`, its sections "Baseline to verify" and "Recheck against `70cad40`") against the current `main`: name the commit, and for each point say whether it still holds or what changed (`types/document.schema.json`, `types/task.schema.json`, `Pins.java`, `DocumentStore`'s ref handling, `PreflightPins.java`, `Preflight.java`, `ReadModel`, `Transitions`, the task contract, `PreflightPinCliTest`, `TicketWaitsCliTest`). Then record a reproducible pre-change test run: the commit, the command (`mvn -q -f <abs>/pom.xml verify` through the Bash tool, see CLAUDE.md), the JDK and Maven versions, the result and the number of tests per module (from `target/surefire-reports`), and the test methods of `PreflightPinCliTest` and `TicketWaitsCliTest` by name, which the later Tasks port one by one. Finally the Workspace inventory the migration starts from: the Tasks that carry `preflight-pin` with their status, the Tasks with a pending Quality check, and the Task and ticket files that contain U+FFFD.

Write it all into `architecture/roadmap/reviews/phase-5b-baseline.md`, which the P5b review cites for its 'Done when' item 8. Change no code; this Task builds nothing, so `mvn verify` is run only for the record.

## History

- 2026-12-09T10:03:30.337809900Z r1 agent:meta create content — created
- 2026-12-09T10:14:18.955857200Z r2 agent:reviewer [draft → in-progress] start lifecycle — started
- 2026-12-09T10:14:37.515534900Z agent:reviewer log lifecycle — Preflight: nothing found; checked description against TICKET-0151 item 2, the phase file, I0's baseline sections, the Detail tickets naming T-0113 (only TICKET-0151, already an input) and the open tickets (none decides the baseline; TICKET-0148 only scopes the U+FFFD list)
- 2026-12-09T10:14:42.116230600Z r3 agent:reviewer [in-progress → open] finish lifecycle — finished the Preflight: Preflight found nothing to settle; the Task is complete as described.
- 2026-12-09T10:14:52.462398100Z r4 agent:reviewer [open → in-progress] start lifecycle — started
- 2026-12-09T10:21:25.530279200Z agent:reviewer log lifecycle — Rechecked I0's baseline at 6d76d7a: no code or schema change since 70cad40, only CONTEXT.md; added DocumentStore, TaskModule's StorePolicy and finishQualityCheck's advance, which I0 does not name
- 2026-12-09T10:21:28.515208800Z agent:reviewer log lifecycle — Pre-change mvn verify at 6d76d7a: exit 0, 1698 tests in 8 modules, none failing (JDK 21.0.13.1, Maven 3.10.0); listed the 25 + 15 test methods to port
- 2026-12-09T10:21:31.664114100Z agent:reviewer log lifecycle — Inventory: 38 Tasks with preflight-pin (37 done, T-0113 in-progress), no pending Quality check, 6 files with U+FFFD (3 pinned done Tasks, 3 resolved tickets, bodies only); 5 pinned done Tasks keep a leftover stage that an at-task write would remove
- 2026-12-09T10:21:35.907343200Z r5 agent:reviewer [in-progress → in-review] finish lifecycle — finished: Wrote architecture/roadmap/reviews/phase-5b-baseline.md: I0's baseline holds at 6d76d7a, green pre-change run of 1698 tests, the Pin test methods, and the inventory. Reviewer, look at: the leftover stage on T-0073-0076 and T-0083, which a migration through at-task's code would remove, against the phase file's 'byte-identical' (for T-0116's Preflight); the inventory to be retaken by T-0117, since T-0114's Preflight will still write a legacy Pin; finishQualityCheck also advancing the Pin; ref items being open objects whose extra keys survive store writes untested.; waiting for review
- 2026-12-09T10:35:30.012895400Z r6 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0110
- 2026-12-09T13:30:20.874140400Z r7 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
