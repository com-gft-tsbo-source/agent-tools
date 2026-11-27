---
id: TICKET-01M8EGSPYB80XZ3Q00V1P4MNA8
handle: TICKET-0042
type: ticket
title: Refusing an unsubmitted Review Report
status: resolved
revision: 1
created: 2026-11-27T12:48:31.691721800Z
updated: 2026-11-27T12:48:31.691721800Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY7DDFZ27ATSZQRN9QW
    rel: depends-on
    handle: TICKET-0030
  - id: TICKET-01M8EGSPY9V490FY6H9QRJN2NN
    rel: depends-on
    handle: TICKET-0035
  - id: TICKET-01M8EGSPY9QF98G6EVNN0PNS07
    rel: depends-on
    handle: TICKET-0040
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY7DDFZ27ATSZQRN9QW
    rel: amends
    handle: TICKET-0030
kind: grilling
gist: '`review submit` takes the Report''s status from its one `find` and accepts
  only `review` or `approved` (`draft` and `superseded` exit 5), checked after its
  type and `reviews` reference; the message names `at-doc submit <Handle> --revision
  n` with the real values.'
resolved: 2026-11-27T12:48:31.609978200Z
---
# Refusing an unsubmitted Review Report

## Question

Detailing T-0015 ([Submitting a Review Report](TICKET-0030-submitting-a-review-report.md)) against the code left four points open:

- Submitting a Review Report says `at-task` reads the Review Report's status through `at-doc show`. Since [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md), `at-task` makes one lazy `at-doc find` per invocation over every status, and `Documents.Item` already carries `status`. Where does the status come from?
- It accepts `review` or `approved`. What about a `superseded` Review Report?
- Where in `review submit`'s checks does the status check go, and what does the refusal say?
- REVIEW-0012 is still a `draft` while linked to the `done` T-0006, the same case as REVIEW-0007 there.

## Resolution

> Amended by [Detailing the review submit Pin check](TICKET-0086-detailing-the-review-submit-pin-check.md): after the status come R's `--revision` (exit 4), its `reviews` Pin present (exit 5) and equal to the Task's revision (exit 4), then the verdict (item 3).

> Amended by [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md): after the status, `review submit` checks the Review Report's `--revision` and its `reviews` pin against the Task's revision (item 3).

> Amended by [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md): the message names `at-doc submit` again (item 4).

> Amended by [The review Executable](TICKET-0053-the-review-executable.md): the message names `at-review submit` instead of `at-doc submit` (item 4).

> Amended by [No status field in the review submit refusal](TICKET-0043-no-status-field-in-the-review-submit-ref.md): the refusal carries no extra field; `status` in a problem stays the RFC 9457 status code.

Proposed by the agent, decided by the human while detailing T-0015. Amends [Submitting a Review Report](TICKET-0030-submitting-a-review-report.md) (items 1 and 2). No new term, no ADR.

1. **Status from `find`**: `review submit` takes the Review Report's status from the entry of the invocation's one `find` (`Documents.Item.status`), which already covers every status. No `show` call and no change to the port `Documents`, following [Handing at-task's Document reads to at-doc](TICKET-0035-handing-at-task-s-document-reads-to-at-d.md) (item 2) and [In-process calls between Tools](TICKET-0040-in-process-calls-between-tools.md) (item 7): `at-task` filters what `find` returns itself, and `show` is only for bodies.
2. **Only `review` and `approved`**: a Review Report in `draft` or `superseded` is refused (exit 5), for both verdicts. A superseded Report's verdict has been replaced by its approved successor, and the message says to link that successor.
3. **Order of the checks**: the Task is `in-review` → the Report exists → it is a `review-report` → it has a `reviews` reference to the Task → its status → its verdict. A Report of the wrong type or for another Task is refused for that first, whatever its status.
4. **Message**: it names the real Handle and revision, e.g. `REVIEW-0003 is a draft; submit it first: at-doc submit REVIEW-0003 --revision 2`. The problem carries `status`. The description of `review.submit` in `at-task`'s `openapi.yaml` names the precondition.
5. **REVIEW-0012**: the human approves it with `at-doc approve REVIEW-0012 --revision 1`. There is no lint rule for a done Task approved by an unsubmitted Report.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/042-refusing-an-unsubmitted-review-report.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.609978200Z r1 agent:author — imported
