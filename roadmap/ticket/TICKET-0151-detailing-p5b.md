---
id: TICKET-01M9D471K4Q61CT1AFZA9CX5TH
handle: TICKET-0151
type: ticket
title: Detailing P5b
status: resolved
revision: 3
created: 2026-12-09T10:05:04.519288300Z
updated: 2026-12-09T10:05:06.767570100Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M9D0F32B1B71VQCPPBYDTHF9
    rel: details
    handle: TICKET-0149
  - id: TICKET-01M9D419A2X2DXR1RZ3E3ECY9J
    rel: details
    handle: TICKET-0150
kind: detail
tasks:
  - T-0113
  - T-0114
  - T-0115
  - T-0116
  - T-0117
  - T-0118
  - T-0119
  - T-0110
  - T-0112
gist: 'Detailing P5b: T-0113 to T-0119 in Group p5b (baseline, Pins in refs in schema
  and common, at-task''s Pin in refs, at-migrate preflight-pins, migrating this Workspace,
  review, close), then T-0110 Detail P6; the human runs the migration; the report
  stays committed.'
resolved: 2026-12-09T10:05:06.751739400Z
---
# Detailing P5b

## Question

How the Tasks of P5b (Reference-native Preflight Pins) are cut and ordered, and how its open points below the decisions are pinned down.

## Resolution

Grilled with the human on 2026-12-09 in T-0112 (Detail P5b, its History holds the rounds). Pins down the implementation of [Reference-native Preflight Pins](TICKET-0149-reference-native-preflight-pins.md) and [The legacy Preflight Pin while P5b is built](TICKET-0150-the-legacy-preflight-pin-while-p5b-is-bu.md), without amending them.

1. **The Tasks of Group `p5b` (G-0007), in this order**, each depending on the one before: T-0113 the baseline; T-0114 Pins in refs, schema and `common` (0149 items 6 to 9 and 11); T-0115 `at-task`'s Preflight Pin in refs (items 7 to 10 and 12); T-0116 `at-migrate preflight-pins` (items 13 to 16); T-0117 migrating this Workspace; T-0118 P5b review; T-0119 Close P5b; T-0110 Detail P6, moved from `p5` into `p5b`, depends on T-0119. Roles: reviewer for T-0113 and T-0118, coder for T-0114 to T-0116, meta for T-0117, T-0119 and T-0110; all `review: human`, the no-code Tasks labelled `no-code`. Branches `p5b/<short-name>`. No split of P5b.
2. **The baseline** is a Task of its own: it rechecks the proposal I0's baseline against `main`, records a reproducible pre-change test run (commit, command, versions, tests per module, the test methods of `PreflightPinCliTest` and `TicketWaitsCliTest` by name) and the Workspace inventory (Tasks with `preflight-pin`, pending Quality checks, files with U+FFFD) in `architecture/roadmap/reviews/phase-5b-baseline.md`, which the review cites for 'Done when' item 8.
3. **The legacy field between T-0115 and T-0116** (as 0150 decides): T-0115 stops reading `preflight-pin` and keeps the old stale check as a class of its own; T-0116 moves it into `tools/migrate` and brings the `lint` error and the refusal of `next` and `start`.
4. **Tests**: T-0115 ports `PreflightPinCliTest` and `TicketWaitsCliTest` to the new form, one equivalent assertion each, and adds the missing cases of 'Done when' items 3, 4 and 7; T-0116 adds the old and new agreement test on a legacy fixture ('Done when' item 2).
5. **Running the migration** (T-0117): `at-migrate` is a human command; the agent asks the human for the dry run and `--apply`, checks the report against the baseline's inventory, then `lint` and `next`. The report, `architecture/roadmap/reviews/phase-5b-migration-report.md`, stays committed as the backup.
6. **Docs**: each code Task brings its contract up to date; T-0115 rewrites the `preflight-pin` lines of `tools/CLAUDE.md`; T-0116 checks README's `at-migrate` row; the review checks 'Done when' item 8. `CONTEXT.md` got its terms with TICKET-0149.
7. **Inputs**: every Task names this ticket and TICKET-0149 by glob, the code Tasks and T-0117 also TICKET-0150 and the baseline file; T-0114 TICKET-0083 and -0085; T-0115 TICKET-0120, -0129, -0134 and -0137; T-0116 TICKET-0129 and the proposal; the review and the closing as in P5. TICKET-0141 and TICKET-0148, open, are named in the text only.

## History

- 2026-12-09T10:05:04.412711200Z r1 agent:meta ticket create content — created
- 2026-12-09T10:05:05.759569300Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-09T10:05:06.758089500Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
