---
id: TICKET-01M96KSBZZV8090M47J2BXSMGM
handle: TICKET-0145
type: ticket
title: Detailing the Quality-check Stage
status: resolved
revision: 3
created: 2026-12-06T21:22:32.582395719Z
updated: 2026-12-06T21:22:40.556867432Z
author: agent:coder
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: details
    handle: TICKET-0033
  - id: TICKET-01M8EGSPY494CJE1VR8FC21Y8F
    rel: details
    handle: TICKET-0019
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: details
    handle: TICKET-0142
kind: detail
tasks:
  - T-0101
  - T-0102
gist: 'Detailing the Quality-check Stage: finish counts the quality-check Findings
  since the Run''s start (none is a Failed Run), errors add the input quality-check,
  a pending Quality check checks no Preflight Pin.'
resolved: 2026-12-06T21:22:40.548360566Z
---
# Detailing the Quality-check Stage

## Question

Which Finding the Quality-check Run's finish reads, how it becomes an input of the next Execute, and how the Preflight Pin treats a pending Quality check.

## Resolution

Grilled with the human on 2026-12-06 in the Preflight of T-0101. Pins down the implementation of [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) item 5, [Structured Findings](TICKET-0019-structured-findings.md) and [Stages and Dialogues in the one value](TICKET-0142-stages-and-dialogues-in-the-one-value.md) items 1 and 4, as [Detailing P5](TICKET-0143-detailing-p5.md) cut them into T-0101 and T-0102, without amending them.

1. **The Quality-check Run's output**: `finish` in the Stage counts every Finding of the Kind `quality-check` with a `derives-from` reference to the Task written since the start of this Quality-check Run, draft or approved. None, or an error of `at-doc lint` on one, is a Failed Run (`attempts` + 1, a Blocker above the attempts limit, back to the Stage's entry). The counted Findings are approved on `finish`, as Execute's are; an `error` item in any of them counts.
2. **The Finding as an input of the next Execute**: errors add the input `{name: quality-check, id: <Finding>}`, replacing an earlier input of that name, as a Review's changes requested add `review`; the Finding is approved, so no `min-status`. Notes only add no input.
3. **The Preflight Pin protects Execute only**: a start of a pending Quality check (`open �� quality-check`) checks no Pin, `list` shows no `�� preflight` for it, and an `update` of a precondition leaves it in the Stage. The next Execute after errors checks the Pin as usual.

## History

- 2026-12-06T21:22:32.528112596Z r1 agent:coder ticket create content — created
- 2026-12-06T21:22:38.981730837Z r2 agent:coder [open → claimed] claim lifecycle — claimed
- 2026-12-06T21:22:40.550834440Z r3 agent:coder [claimed → resolved] ticket resolve content — resolved
