---
id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
handle: TICKET-0143
type: ticket
title: Detailing P5
status: resolved
revision: 3
created: 2026-12-06T20:40:06.521050862Z
updated: 2026-12-06T20:40:12.895571955Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: details
    handle: TICKET-0142
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: details
    handle: TICKET-0033
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: details
    handle: TICKET-0057
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: details
    handle: TICKET-0080
  - id: TICKET-01M8S45QKDXVXCCJXP4VT5YXMB
    rel: details
    handle: TICKET-0121
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: details
    handle: TICKET-0132
  - id: TICKET-01M907P58DDFX8K9P7WMDC19VT
    rel: details
    handle: TICKET-0140
kind: detail
tasks:
  - T-0100
  - T-0101
  - T-0102
  - T-0103
  - T-0104
  - T-0105
  - T-0106
  - T-0107
  - T-0108
  - T-0109
  - T-0110
gist: 'Detailing P5: T-0100 to T-0110 in Group p5 (Quality-check block, Stage and
  command, Consult Levels, consult and dialogue, resume and the waiting human, the
  optional Blocker answer, the JSON test, review, close, Detail P6); always on both
  blocks; Finding Kind quality-check with severity; consult limit 3; a minimal dialogue/consult
  in P5.'
resolved: 2026-12-06T20:40:12.886757031Z
---
# Detailing P5

## Question

How the Tasks of P5 (Stages and Dialogues) are cut and ordered, and how its open points below the decisions are pinned down.

## Resolution

Grilled with the human on 2026-12-06 in T-0099 (Detail P5, its History holds the rounds). Pins down the implementation of [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md), [Planned dialogues with the human](TICKET-0057-planned-dialogues-with-the-human.md), [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md), [The Preflight in P3](TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) item 2, [Task status and Stage as one value](TICKET-0132-task-status-and-stage-as-one-value.md), [Angle brackets escaped as HTML entities in JSON output](TICKET-0140-angle-brackets-escaped-as-html-entities.md) and [Stages and Dialogues in the one value](TICKET-0142-stages-and-dialogues-in-the-one-value.md), without amending them.

1. **The Tasks of Group `p5` (G-0006), in this order**, each depending on the one before, Stages first, then Dialogues: T-0100 the Quality-check block, `always` on both blocks and the Finding Kind `quality-check`; T-0101 the Quality-check Stage; T-0102 the human command `at-task quality-check`; T-0103 Consult Levels; T-0104 `consult` and `dialogue`; T-0105 `resume`, `awaiting-human` in `waiting-for-human` and the built-in `dialogue/consult`; T-0106 the optional Blocker answer; T-0107 the JSON regression test (TICKET-0140); T-0108 P5 review; T-0109 Close P5; T-0110 Detail P6. Roles: coder for T-0100 to T-0107, reviewer for T-0108, meta for T-0109 and T-0110; all `review: human`, the no-code Tasks labelled `no-code`. Branches `p5/<short-name>`. No split of P5.
2. **`always`**: both blocks, default `false`. The Quality check's `false` runs it after the first Execute only, `true` after every Execute. The Preflight's `true` sends every rework entry into `open` (a Review's changes requested, Quality-check errors) to `draft`; `false` leaves it to the Preflight Pin.
3. **The Finding Kind `quality-check`**: `types/finding.kind-quality-check.schema.json`, one item per issue with `severity: error | note`. The Quality-check Run's output is that Finding; `finish` in the Stage reads its items. Errors send the Task to `open` (Execute) with `rework` + 1, a Blocker above the rework limit, and the Finding becomes an input of the next Execute; notes only let it go on. No `at-finding`.
4. **The consult limit** is `task.consult-limit` in `.agent-tools/config.yaml`, beside `attempts-limit` and `rework-limit`, default 3 per entry into the Stage.
5. **Templates before P9**: P5 ships a minimal built-in, codebase-agnostic `dialogue/consult` (the Stage's rendered Prompt, the History since the Stage was entered, the open Dialogue entry and its progress, the pointer to the grilling skill), rewritten in P9. The `quality-check-*` templates stay in P9: `render --task` renders the block's `template`, and a missing one fails as for any Stage; tests use a scratch template. `preflight-task` and `work-on-task` stay unchanged; the Prompt data carries `task.consult` for P9.
6. **The `consult` outcome**: P5 builds the `at-task` side; the Run outcome the prompt-runner records is left to P6.
7. **Inputs**: every Task names this ticket and TICKET-0142 by glob; T-0100 to T-0102 also 0033, 0132 and 0121, T-0101 and T-0102 0019; T-0103 to T-0105 0080, 0057 and 0132, T-0105 also 0120; T-0106 0080; T-0107 TICKET-0140. Detail P6 names TICKET-0141, open, in its text only.

## History

- 2026-12-06T20:40:06.464283743Z r1 agent:meta ticket create content — created
- 2026-12-06T20:40:11.773351059Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-06T20:40:12.889612808Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
