---
id: TICKET-01M8V0PQ676876YTC28W9EB2EA
handle: TICKET-0123
type: ticket
title: Faster approvals with at-review
status: resolved
revision: 3
created: 2026-12-02T09:17:24.065956700Z
updated: 2026-12-02T09:17:37.506690700Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYCJZY0W9HH947GYKBW
    rel: amends
    handle: TICKET-0053
kind: grilling
gist: at-review create --verdict approved pre-fills a draft an Agent may write; at-review
  submit moves a draft whose verdict is approved straight to approved and links it,
  so the Task is done in one human command; changes-requested and at-doc submit unchanged.
resolved: 2026-12-02T09:17:37.496838700Z
---
# Faster approvals with at-review

## Question

Approving a Task takes several commands of `at-review`: `create` makes a draft Review Report ([The review Executable](TICKET-0053-the-review-executable.md) item 4), `submit` moves it to `review` and links it, and the report stays in `review` unless the human also runs `approve`, which never links (item 5). The human wants an approval to take fewer steps, while an Agent may still write the approval's text and the human keeps control over approving. What does `at-review create --verdict approved` create, and what does `submit` do with it?

## Resolution

Grilled with the human on 2026-12-02 as a free-standing idea, without recording. Amends [The review Executable](TICKET-0053-the-review-executable.md) items 4 and 5. No new term. Built in P3 by the Task "Approve a Review Report on submit", before T-0067.

1. **`create --verdict approved` pre-fills**: `at-review create --task T-NNNN --verdict approved` still creates a `draft`, with a body pre-filled as an approval (a Summary saying the Task is approved, no Findings). An Agent or the human may write the approval's text into it and record it with `revise`; the verdict may be changed the same way.
2. **`submit` approves an approving draft**: `at-review submit` on a draft whose verdict is `approved` when `submit` runs moves it straight to `approved` (recorded in `approved` as by `approve`) and links it to its Task, so the Task goes to `done` in the one human command. A report already in `review` or `approved` is only linked, as before.
3. **Unchanged**: `--verdict changes-requested` creates a draft as today, and `submit` moves it to `review` and links it; `at-review approve` stays; `at-doc submit` of a Review Report moves it to `review` and does not link ([Detailing the human Frontends](TICKET-0065-detailing-the-human-frontends.md) item 6); [Submitting a Review Report](TICKET-0030-submitting-a-review-report.md) item 1 holds, since `at-task review submit` sees an `approved` report. `submit` and `approve` of `at-review` stay human commands: the human keeps control over approving.

Parked (ideas for later, none blocking): a `find` command for `at-task`; `labels` on every type; a format `pfields`, `fields` with the prettifying rules of the md lists. The md lists themselves (columns, the `/` of `type/kind` and `status/state`, the refs column) are decided in their Task, not here.

## History

- 2026-12-02T09:17:24.003693100Z r1 agent:meta — created
- 2026-12-02T09:17:36.442544400Z r2 agent:meta [open → claimed] — claimed
- 2026-12-02T09:17:37.501883300Z r3 agent:meta [claimed → resolved] — resolved
