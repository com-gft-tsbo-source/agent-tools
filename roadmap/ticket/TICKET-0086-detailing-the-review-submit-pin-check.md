---
id: TICKET-01M8EGSPYGXS0DZN5BQTH8JHH3
handle: TICKET-0086
type: ticket
title: Detailing the review submit Pin check
status: resolved
revision: 1
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-11-27T12:48:31.696523900Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: depends-on
    handle: TICKET-0083
  - id: TICKET-01M8EGSPYGVGQT4F46VZQ31W3N
    rel: depends-on
    handle: TICKET-0085
  - id: TICKET-01M8EGSPYB80XZ3Q00V1P4MNA8
    rel: amends
    handle: TICKET-0042
  - id: TICKET-01M8EGSPYGB2AAEFW77YY3FN0F
    rel: amends
    handle: TICKET-0083
  - id: TICKET-01M8EGSPYGVGQT4F46VZQ31W3N
    rel: amends
    handle: TICKET-0085
kind: grilling
gist: 'T-0052: History lines record their revision as `rN`; `review submit` checks
  R''s `--revision`, then its `reviews` Pin present (exit 5) and equal to the Task''s
  revision (exit 4, listing the History lines after it); `at-review submit` checks
  the Pin before writing and passes R''s revision after its submit; agent+human stays
  strict; `log` raises no revision.'
resolved: 2026-11-27T12:48:31.622344600Z
---
# Detailing the review submit Pin check

## Question

Detailing T-0052, which builds items 8–10 of [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md) in `at-task` and `at-review`. Today `at-task review submit` takes no revision and its writes never check the Task's; `at-review submit` passes only the Task and the report to it, although submitting a draft raises the report's revision first; `at-review create` already stamps the `reviews` Pin, since T-0051 stamps it in `DocumentStore`; `at-review` reads only `{id, handle, state}` of the Task through its port `Tasks`. 083 item 8 wants the exit-4 message to list "the History entries between" the two revisions, but History lines carry no revision and `at-task log` appends a line without raising it (T-0051 is at revision 6 with 8 lines). Open: which entries the message lists, the order of the new checks, the refusals' messages and fields, how `at-review` checks the Pin without Task History, which revision it passes on, agent+human reviews, what is left of `create`, the docs and the outputs.

## Resolution

> Amended by [Renewing a stale review Pin](TICKET-0088-renewing-a-stale-review-pin.md): no `--format md` rendering of the refusal, its History lines stay in `history` (item 4); the hint to renew a Pin follows R's status: `revise` for a draft, `rework` then `revise` for a report in review, `supersede` for an approved one (items 3, 4 and 6).

Grilled with the human on 2026-11-24. Amends [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md) (items 8 and 9), [Detailing pins in common](TICKET-0085-detailing-pins-in-common.md) (item 5: `log` raises no revision) and [Refusing an unsubmitted Review Report](TICKET-0042-refusing-an-unsubmitted-review-report.md) (item 3: the order of the checks). No new term, no ADR.

1. **History lines record their revision**: every write that raises a Task's revision writes its revision as `rN` right after the instant, `- <instant> r7 <author> [run …] [<from> → <to>] — <text>`, `created` included (`r1`). A `log` line, which raises no revision, has none. Readers of a line treat the marker as optional, so old lines still read. Listing by timestamp was rejected (nobody knows when a Pin was written, and the report's `updated` moves on `submit` and `approve`), and so was making `log` raise the revision (an Agent's log would make every reviewer's Pin stale), and dropping the list from the message (083 item 8 relies on it to make renewing cheap).
2. **`at-task review submit <T> --report <R> --revision <n>`**: `--revision` is R's and required. The checks, in order: T is `in-review` → R exists → it is a `review-report` → it has a `reviews` ref to T → its status → R's revision (exit 4, the usual conflict with `revision`) → the `reviews` ref has a Pin (exit 5) → the Pin equals T's revision (exit 4) → verdict and review mode. R's own revision comes first because its Pin means nothing until R is read again.
3. **No Pin** (exit 5): `REVIEW-0003 has no Pin on its reviews ref to T-0052; add "revision: 9" to that ref, then: at-review revise REVIEW-0003 --revision 2`, naming T's current revision and R's revision; `revise` takes no `--ref` ([Detailing pins in common](TICKET-0085-detailing-pins-in-common.md), item 6). The problem carries `revision` (R's) only.
4. **A stale Pin** (exit 4): `REVIEW-0003 is pinned at T-0052 revision 7, which is now at 9; read what changed, renew the Pin ("revision: 9" on its reviews ref), then: at-review revise REVIEW-0003 --revision 3`. The problem carries `pinned`, `current` (T's revision) and `history`, the History lines after the last line marked at or below the Pin, oldest first, `log` lines included. `--format md` shows the message, then the lines as a list.
5. **agent+human stays strict**: the Agent's link of an agent+human review raises the Task's revision ("approved by an Agent …; waiting for the human"), so a human's report pinned before it is stale and the human renews its Pin after looking. An exception for that one History entry was rejected.
6. **`at-review submit`** checks the Pin itself, after the check that T is `in-review` and before anything is written: `Tasks.Task` gains `revision` from the `at-task show` it already makes. No Pin is exit 5 with the hint of item 3; a Pin unequal to T's revision is exit 4 with `pinned` and `current`, the message naming `at-task show <T>` for the History. Only `at-task` lists the History, so the `doc` module never parses Task History. Carrying the History lines into `doc`, and a `--dry-run` of `at-task review submit` called first, were rejected.
7. **The revision passed on**: `at-review submit` passes R's revision after its own submit (a draft's submit raises it), and the stored one for a report in `review` or `approved`. The port becomes `Tasks.submitReview(task, report, revision)`; the doc tests' fake `at-task` contract and `FakeTaskModule` take `revision`.
8. **`at-review create`** already stamps the Task's revision on its `reviews` ref (T-0051). T-0052 only adds tests with a Task revision other than 1: a way to set it in `FakeTaskModule`, and an end-to-end test in `ReviewExecutableCliTest`.
9. **`log` raises no revision**: 085 item 5 says a Pin on a Task by another rel "would turn stale on every log entry", and the description of `at-task resolve` says "any write raises it"; neither holds for `log`. The decision stands, since every other write raises the revision; T-0052 fixes the `resolve` description.
10. **Tests**: `TaskCliTest.ReviewSubmit` (reports with a Pin, `--revision` passed; a stale R revision, a missing Pin, a stale Pin with History lines including a `log` line, its `--format md`), the History marker written and read, `ReviewCliTest.Submit` (the Pin checks before anything is written, the revision passed on after a draft's submit), `ReviewExecutableCliTest` end to end, and the agent+human tests `agentPlusHumanNeedsTheAgentFirstAndTheHumanLast` and `aHumanReviewNeedsAHumansReportAndASecondSubmitLinksIt` renewing the human's Pin.
11. **Docs and outputs**: T-0052 updates `tools/CLAUDE.md` and `architecture/README.md`, which show `review submit` without `--revision`. Its outputs are the contracts `tools/task/src/main/resources/openapi.yaml` (`review.submit` with `Revision` and its description, the `resolve` description) and `tools/doc/src/main/resources/openapi.yaml` (the Pin check in `review.submit`'s description), and `History.java` (the marker).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/086-detailing-the-review-submit-pin-check.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
