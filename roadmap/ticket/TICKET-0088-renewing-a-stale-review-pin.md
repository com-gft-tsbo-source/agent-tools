---
id: TICKET-01M8EGSPYGTSCGT2ZEG9EK17TX
handle: TICKET-0088
type: ticket
title: Renewing a stale review Pin
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGXS0DZN5BQTH8JHH3
    rel: depends-on
    handle: TICKET-0086
  - id: TICKET-01M8EGSPYGRS2ZVCDREM4AHPBP
    rel: depends-on
    handle: TICKET-0087
  - id: TICKET-01M8EGSPYGXS0DZN5BQTH8JHH3
    rel: amends
    handle: TICKET-0086
kind: grilling
gist: 'T-0052: the stale-Pin refusal has no md rendering, its History stays in `history`;
  the hint to renew a Pin follows the report''s status: `revise` (draft), `rework`
  then `revise` (review), `supersede` (approved).'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Renewing a stale review Pin

## Question

Working on T-0052 against [Detailing the review submit Pin check](TICKET-0086-detailing-the-review-submit-pin-check.md) found two points that contradict the code. Item 4 wants `--format md` to show the History lines of a stale-Pin refusal, but every problem is printed as JSON on stderr. Items 3 and 4 hint `at-review revise R` to renew a Pin, but `revise` works only on a draft, while `at-task review submit` accepts only a report in `review` or `approved`; renewing their Pin needs `rework` (review → draft) or `supersede` (approved → a new draft with the refs and Pins copied), both human commands.

## Resolution

Decided by the human on 2026-11-24 on the Blocker of T-0052. Amends [Detailing the review submit Pin check](TICKET-0086-detailing-the-review-submit-pin-check.md) (items 3, 4 and 6). No new term, no ADR.

1. **No Markdown for the refusal**: the History lines of a stale Pin travel only in the problem's `history` field, as [Errors as JSON, reports in the requested format](TICKET-0087-errors-as-json-reports-in-the-requested.md) decides for every error. The `--format md` sentence of 086 item 4 is dropped.
2. **The hint follows R's status**, in `at-task review submit` and in `at-review submit` alike, for a missing and for a stale Pin; `c` is the Task's current revision, `n` R's:
   - `draft` (met only by `at-review submit`, which checks before it submits): `add "revision: c" to its reviews ref, then: at-review revise R --revision n`;
   - `review`: `send it back to draft with at-review rework R --revision n, add "revision: c" to its reviews ref, then: at-review revise R`;
   - `approved`: `start a successor with at-review supersede R --revision n and renew the Pin ("revision: c") there`.

   The opening of each message stays as 086 words it (`R has no Pin on its reviews ref to T; …`, `R is pinned at T revision p, which is now at c; read what changed, …`).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/088-renewing-a-stale-review-pin.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
