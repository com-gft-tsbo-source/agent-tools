---
id: TICKET-01M8EGSPYGAY6QBFDCQKJH5CFV
handle: TICKET-0081
type: ticket
title: Detailing Run and Lease in common
status: resolved
revision: 2
created: 2026-11-27T12:48:31.696523900Z
updated: 2026-12-03T13:20:50.670849000Z
author: agent:author
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPYFR3X8QWPVYHRCQ479
    rel: depends-on
    handle: TICKET-0058
  - id: TICKET-01M8EGSPYFR3X8QWPVYHRCQ479
    rel: details
    handle: TICKET-0058
kind: detail
gist: 'T-0036 builds `common.usecase.Lease`, a pure class over the frontmatter with
  `Fields(claimedStatus, releasedStatus, startField)` per type: `claim`, `expired`,
  `release` (aborted or failed, attempts against a passed limit), `end`, `renew` (the
  length always passed by the caller) and the release checks; each Tool keeps its
  loop, writes, History and consequences (`task`''s Blocker); `failedRun`, `finish`
  and `raiseBlocker` go through it too, `Iteration.attempt` does not.'
resolved: 2026-11-27T12:48:31.622344600Z
tasks:
  - T-0036
---
# Detailing Run and Lease in common

## Question

Detailing T-0036, which moves Run and Lease into `common` as [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) item 3 decides. Today `task` sets and clears the Lease fields in five places (`Recovery.releaseNow`, and `start`, `finish`, `failedRun` and `raiseBlocker` on a running Task in `Transitions`) and counts attempts in three (`Recovery.releaseNow`, `Transitions.failedRun`, `Iteration.attempt`, the last without a Run). A ticket of `roadmap` is claimed with the status `claimed` and the field `claimed` where a Task has `in-progress` and `started` ([The roadmap contract](TICKET-0059-the-roadmap-contract.md) items 8, 9), and its Lease length depends on its kind (item 13). Open: the shape of the class and how a Tool hands its Documents in, what "fields and statuses per type" means, what stays in each Tool, which of `task`'s code goes through the Lease, how the attempts limit leads to its consequence, what the renewal option is, which outcomes it knows, where the release checks live, and what the tests cover.

## Resolution

Grilled with the human on 2026-11-24. Amends [Moving shared machinery into common](TICKET-0058-moving-shared-machinery-into-common.md) (item 3: the Lease is a pure class over the frontmatter; the renewal is a method `renew`, not a flag). No new term, no ADR. A pure refactor for `task`.

1. **A pure class over the frontmatter**: `com.gft.tsbo.agenttools.common.usecase.Lease`, beside `Readiness` and `DocumentStore`, works on a Document's frontmatter map (`Map<String, Object>`), the map `task` already edits inside its edit step: `claim(fm, run, now, length)`, `expired(fm, now)`, `release(fm, outcome, limit)`, `end(fm)`, `renew(fm, now, length)`. It neither reads nor writes Documents; reading, writing through the store, the revision check and the History stay with each Tool.
2. **Fields and statuses per type**: a record `Lease.Fields(claimedStatus, releasedStatus, startField)`; `task` passes `in-progress`, `open`, `started`, `roadmap`'s ticket `claimed`, `open`, `claimed`. The names `run`, `lease-until` and `attempts` are fixed in `common`.
3. **What stays in each Tool**: the loop over its own Documents for releasing expired Leases (`next`, `ready`, `start`) and for `recover`, the write and the History line. The wording of the release line (`released (<outcome>): <reason>`) and the reason `lease expired` are constants of `Lease`, so `roadmap`'s History reads like `task`'s.
4. **What in `task` goes through the Lease**: `start` claims; `release`, `releaseExpired` and `recover` release; `failedRun` (outputs failing their checks on `finish`) is `release(fm, failed, limit)`; `finish` and `raiseBlocker` on a running Task call `end(fm)`, which clears `run`, the start field and `lease-until` and counts no attempt. `Iteration.attempt` (a failed production or expansion, no Run) stays as it is.
5. **The attempts limit**: `release` sets the released status, raises `attempts` for `failed` only, clears the Run fields and returns `Released(attempts, overLimit)`, the limit passed in. The consequence stays with the Tool, in the same edit: `task` adds its Blocker with its own wording.
6. **Renewal**: `renew(fm, now, length)` sets `lease-until` to now plus the length when the node is in its claimed status and does nothing otherwise; a Lease that has expired but is not yet released is renewed too, since the logging Run is evidently alive. `roadmap`'s `log` calls it with the length of the ticket's kind; `at-task log` does not. The length is always passed by the caller, to `claim` as to `renew`, so `common` knows no kinds and no config keys; `task.lease-minutes` and `task.attempts-limit` stay `task`'s.
7. **Outcomes**: `Lease.OUTCOMES` is `aborted` and `failed`. The outcome `consult` ([Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md)) is added by the P3 Task that builds it.
8. **The release checks** move into `Lease`, word for word: `checkRelease(handle, fm, run)` refuses a node not in its claimed status ("X is done, not in-progress.", exit 5, the status taken from `Fields.claimedStatus`) and a Run other than the recorded one ("X runs in RUN-1, not RUN-9.", exit 4).
9. **Tests**: `LeaseTest` in `common`: claim (the fields, with and without a Run), expiry (before, exactly at `lease-until`, after, missing, unparsable), release `aborted` (no attempt) and `failed` (an attempt, over the limit), the two refusals, `end`, renewal (claimed, not claimed, expired). `task`'s tests, `RecoveryCliTest` above all, pass unchanged; no new CLI test.
10. **Outputs of T-0036**: `Lease.java`, `LeaseTest.java`, and `tools/CLAUDE.md` (`Lease` in the `common` usecase line; `Recovery` and `Transitions` claim and release through it).

## History

- 2026-11-27T12:48:30.468215400Z agent:author — imported from architecture/roadmap/tickets/081-detailing-run-and-lease-in-common.md, assignee: Thomas Brunko
- 2026-11-27T12:48:31.622344600Z r1 agent:author — imported
- 2026-12-03T13:20:50.662714200Z r2 agent:meta ticket update content {kind, ref, tasks} — updated
