---
id: TICKET-01M8EGSPY7DDFZ27ATSZQRN9QW
handle: TICKET-0030
type: ticket
title: Submitting a Review Report
status: resolved
revision: 1
created: 2026-11-27T12:48:31.687099000Z
updated: 2026-11-27T12:48:31.687099000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: depends-on
    handle: TICKET-0007
  - id: TICKET-01M8EGSPY6C5RK4WT7VBPG1XJY
    rel: depends-on
    handle: TICKET-0023
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: amends
    handle: TICKET-0007
kind: grilling
gist: '`at-task review submit` refuses a Review Report in `draft` (exit 5); it reads
  the status through `at-doc` and never changes it; the reviewer runs `at-doc submit`
  first.'
resolved: 2026-11-27T12:48:31.607972500Z
---
# Submitting a Review Report

## Question

`at-task review submit <task> --report <REVIEW-…>` takes the verdict of any Review Report that has a `reviews` reference to the Task. [Task model](TICKET-0007-task-model.md) does not say which status the Review Report must have. `at-doc create` writes every Review Report as a `draft`, and REVIEW-0007 was linked to T-0013 while still a draft. That made T-0013 `done` on a verdict nobody had submitted.

- Must `review submit` refuse a Review Report in `draft`? Which status is enough: `review` or `approved`?
- Who moves the Review Report out of `draft`? If `at-task` changed it itself, it would write a Document it does not own ([Document identity and types](TICKET-0006-document-identity-and-types.md), item 3; [Spec/ADR tool and document store](TICKET-0023-spec-adr-tool-and-document-store.md), item 11).

## Resolution

> Amended by [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md): `review submit` takes the Review Report's `--revision` and refuses a report whose `reviews` pin differs from the Task's revision (exit 4) or that has none (exit 5).

> Amended by [Expressive Executables for humans](TICKET-0054-expressive-executables-for-humans.md): the draft refusal names `at-doc submit <Handle> --revision n` again, the Agent's path (item 1).

> Amended by [The review Executable](TICKET-0053-the-review-executable.md): the draft refusal names `at-review submit <Handle> --revision n`, which submits the Review Report and links it in one command (item 1).

> Amended by [Refusing an unsubmitted Review Report](TICKET-0042-refusing-an-unsubmitted-review-report.md): the status comes from the entry of `at-task`'s one `find`, not from `show`; a `superseded` Review Report is refused too; the refusal names the real Handle and revision; REVIEW-0012 is approved by the human with `at-doc approve`.

Proposed by the agent, decided by the human. Amends [Task model](TICKET-0007-task-model.md) (a precondition of `review submit`). No new term, no ADR.

1. **`review submit` refuses a Review Report in `draft`** (exit 5), for both verdicts. `review` or `approved` is enough. The message names the command that submits it: `at-doc submit <Handle> --revision n`.
2. **`at-task` only reads the status**, through the port `Documents` (`at-doc show`). It never changes the Review Report: the reviewer submits it with `at-doc submit` (or approves it with `at-doc approve`) before linking it. Freezing the report as a side effect of `review submit` was rejected, because only `at-doc` writes `at-doc`'s Documents.
3. **Order**: built as its own Task in Group `p2` after T-0005 (`submit`, `approve`) and T-0006 (the port `Documents`).
4. **REVIEW-0007**, linked to the `done` T-0013 as a `draft`, is set to `approved` by hand at the human's request, since `at-doc approve` does not exist yet.

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/030-submitting-a-review-report.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.607972500Z r1 agent:author — imported
