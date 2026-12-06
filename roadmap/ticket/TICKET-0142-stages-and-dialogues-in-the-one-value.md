---
id: TICKET-01M96H7PXKPS768QN82KAMNM8J
handle: TICKET-0142
type: ticket
title: Stages and Dialogues in the one value
status: resolved
revision: 3
created: 2026-12-06T20:37:56.790946332Z
updated: 2026-12-06T20:38:03.557839684Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: amends
    handle: TICKET-0132
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: amends
    handle: TICKET-0033
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: amends
    handle: TICKET-0080
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: amends
    handle: TICKET-0120
kind: grilling
gist: 'A pending Quality check is open with a stored stage; start''s History message
  names its Stage; awaiting-human stores its Stage; a manual Quality check keeps in-review
  or done and returns there through check-return; in-session grilling and consult
  both stay, any ## Dialogue entry counts for required.'
resolved: 2026-12-06T20:38:03.549696744Z
---
# Stages and Dialogues in the one value

## Question

Detailing P5 meets gaps the Stage and Dialogue decisions leave open: where a pending Quality check lives once open is no longer always Execute, how History tells which Stage a start starts, what awaiting-human stores, where a manual Quality check of a done or in-review Task returns, and how the in-session grilling of a Preflight relates to consult and the Consult Level required. How are they settled?

## Resolution

Grilled with the human on 2026-12-06 while detailing P5 (T-0099, its History holds the rounds). Amends [Task status and Stage as one value](TICKET-0132-task-status-and-stage-as-one-value.md) items 2, 5 and 7, [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) item 7, [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) items 7 and 9 and [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 10. [Angle brackets escaped as HTML entities in JSON output](TICKET-0140-angle-brackets-escaped-as-html-entities.md) was decided in the same session on its own ticket. No new term, no ADR. Built in P5.

1. **A pending Quality check is `open` with a stored Stage**: 0132 item 2's rule, a stored Stage only where the status leaves it open, now covers `open` as well. An `open` Task without a stored Stage is Execute; after Execute's `finish` a Task with a Quality check is `open` with `stage: quality-check`. No new status.
2. **History names the Stage a start starts** (0132 item 5): the line format stays; the message of `start` names the Stage, e.g. "started the Quality check", as `finish` already says "finished the Preflight".
3. **`awaiting-human` stores its Stage** (0132 item 7, 0080 item 8): `preflight` or `execute`, since the status leaves it open; `resume` writes `draft` or `open` through the one value.
4. **A manual Quality check keeps the status** (0033 item 7, 0132 item 7): `at-task quality-check` on `in-review` or `done` keeps the status and stores `stage: quality-check`, so dependants do not wait again; `next` hands the Task out, and `start` moves it to `in-progress �� quality-check`, storing the status it came from in the field `check-return`, written only through the one value. Notes return the Task to `check-return`; errors send it to `open` (Execute) with `rework` + 1. On `open` after Execute the command only sets `stage: quality-check`.
5. **In-session grilling and `consult` both stay** (0120 item 10, 0080 items 7 and 9): an interactive session grills the human directly; `consult` serves a Run without the human (headless from P6, or a human who has left). A Dialogue is any entry of the Task's `## Dialogue` section: `at-task dialogue` may open an entry without a preceding `consult`, so an in-session grilling that records itself there satisfies the Consult Level `required`; `log` entries do not.

## History

- 2026-12-06T20:37:56.746531810Z r1 agent:meta ticket create content — created
- 2026-12-06T20:38:02.443325222Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-06T20:38:03.552079722Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
