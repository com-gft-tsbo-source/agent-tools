---
id: T-01M906PR3001WTR4YHVZD1WZ6G
handle: T-0088
type: task
title: Skip hand-edited tickets when releasing expired Leases
status: done
revision: 9
created: 2026-12-04T09:38:28.594777200Z
updated: 2026-12-09T13:30:20.336258600Z
author: agent:meta
refs:
  - id: T-01M906PHD8PNWSZ7PP9SZK1A1N
    rel: depends-on
    handle: T-0087
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: input
    handle: TICKET-0139
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M906GFE3NZGBP5YR2H7QBKSP
    rel: input
    handle: TICKET-0138
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8RYNS45R8J9HE0V2YZCAA8K
    rel: input
    handle: TICKET-0119
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8EGSPYNFPP9NZ8JJ1K7VHDS
    rel: input
    handle: TICKET-0110
    via:
      - glob
    pins:
      preflight:
        revision: 2
  - id: TICKET-01M906V39HH12SPYGEXTP69KQV
    rel: detailed-by
    handle: TICKET-0139
    pins:
      preflight:
        revision: 3
group: p4
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-4-tool-fixes-and-ticket-prompts.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0139-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0138-*.md
  - name: ticket
    glob: roadmap/ticket/TICKET-0119-*.md
  - name: release-rule
    glob: roadmap/ticket/TICKET-0110-*.md
  - name: review-p2b
    glob: architecture/roadmap/reviews/phase-2b-review.md
outputs:
  - path: tools/roadmap/src/main/resources/openapi.yaml
  - path: docs/agents/issue-tracker.md
  - path: architecture/CLAUDE.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Build [Releasing an expired Lease over a hand edit](roadmap/ticket/TICKET-0119-releasing-an-expired-lease-over-a-hand-e.md) (input `ticket`): the automatic release of expired Leases in `frontier`, `next`, `claim` and `recover` skips a ticket whose Tool fields were edited by hand, leaves its Lease, and reports it under `skipped` with the reason; `at-roadmap lint` reports it; only an explicit `release` frees it (`Claims.releaseExpired()` today calls `releaseNow` without `refuseToolFieldEdits`).

With it, finding 7 of the P2b review (input `review-p2b`): `at-roadmap lint` names `reindex` when a file's revision is below the index's record, and the tracker doc and `architecture/CLAUDE.md` say: after switching branches, run `at-roadmap reindex`.

Settled in the Preflight:

1. **Shape of `skipped`**: `skipped: [{handle, reason}]`, the reason naming the Tool fields with their recorded values. `recover` always carries it beside `released`; `frontier`, `next` and `claim` carry it only when not empty: `frontier` in its body or in its stop's data, `next` in its body or its stop's data (what its own frontier pass found, so `next --claim` does not report a ticket twice), `claim` in its Written response.
2. **What is skipped**: only a ticket whose Lease expired and whose Tool fields were edited by hand (what `Writes.refuseToolFieldEdits` refuses). A hand edit of content alone is still released, folded in as today. Once the Tool fields are restored, the next automatic release frees it again: "only an explicit release" holds while the hand edit stands; nothing records the skip.
3. **lint**: the existing error for a hand edit of Tool fields gets one more sentence when the ticket's Lease has expired too: its expired Lease stays until an explicit release after the restore. No separate issue.
4. **reindex in lint**: when the file's `revision` is below the recorded one, the hand-edit error ends with: the file is older than the index's record, as after switching branches: run at-roadmap reindex. It stays an error; only lint says it, the refusal of a write keeps its text.
5. **Docs**: one line in `docs/agents/issue-tracker.md`, beside the Claim and Progress bullets, and one in `architecture/CLAUDE.md` among its at-roadmap conventions: after switching branches, run `at-roadmap reindex` (the index is local and gitignored). The root `CLAUDE.md` stays as it is.
6. **Contract**: in `tools/roadmap/src/main/resources/openapi.yaml` the descriptions of `frontier`, `next`, `claim` and `recover` say that expired Leases are released first, skipping a ticket with hand edits of Tool fields, listed under `skipped`; `recover`'s response becomes `{released: [Handles], skipped: [{handle, reason}]}`. No ticket cited.

Tests (CliHarness, scratch Workspace): a claimed ticket whose Lease expired and whose Tool fields were edited by hand; each of `frontier`, `next`, `claim` and `recover` leaves it claimed and lists it under `skipped`; a ticket with an expired Lease and only a content hand edit is still released; `release` after restoring the Tool fields frees it; lint's error for that ticket names the expired Lease; lint's error for a file whose revision is below the record names `reindex`.

## History

- 2026-12-04T09:38:28.546206500Z r1 agent:meta create content — created
- 2026-12-04T10:37:01.112803100Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-04T11:10:19.898434500Z r3 agent:coder refine content {description} — refined
- 2026-12-04T11:10:24.073398600Z agent:coder log lifecycle — Preflight: skipped is [{handle, reason}]; recover always carries it, frontier/next/claim only when not empty (body or stop data; next reports its own frontier pass once).
- 2026-12-04T11:10:27.423786600Z agent:coder log lifecycle — Preflight: only an expired Lease with hand edits of Tool fields is skipped; content-only hand edits are released as today; after the restore the next automatic release frees it again.
- 2026-12-04T11:10:31.614239000Z agent:coder log lifecycle — Preflight: lint adds one sentence to the hand-edit error when the Lease has expired too: it stays until an explicit release after the restore.
- 2026-12-04T11:10:35.257053200Z agent:coder log lifecycle — Preflight: lint ends the hand-edit error with run at-roadmap reindex when the file revision is below the record; write refusals keep their text.
- 2026-12-04T11:10:38.682099300Z agent:coder log lifecycle — Preflight: one line each in docs/agents/issue-tracker.md and architecture/CLAUDE.md: after switching branches, run at-roadmap reindex; root CLAUDE.md unchanged.
- 2026-12-04T11:10:42.162125200Z agent:coder log lifecycle — Preflight: openapi descriptions of frontier, next, claim and recover name the skip and skipped; recover response {released, skipped}.
- 2026-12-04T11:10:52.018703300Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled six points with the human (shape of skipped, what is skipped, lint wording incl. reindex, doc lines, contract text) and refined the description and tests.; waiting for approval
- 2026-12-04T11:14:32.916006900Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-04T11:14:44.601346200Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-04T11:18:10.810786100Z agent:coder log lifecycle — Tests first in ClaimCliTest (ExpiredLeaseOverAHandEdit, content-only recover) and LintCliTest (reindex, expired Lease); Claims skips hand-edited tickets in releaseExpired, Checks adds the lint sentences, contract and docs updated.
- 2026-12-04T11:31:42.971000300Z agent:coder log lifecycle — mvn verify green; md output of frontier, next, claim, recover, lint and the busy stop checked by hand in a scratch Workspace with a 1-minute Lease.
- 2026-12-04T11:31:47.752352400Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Expired Leases over a hand edit of Tool fields are skipped by frontier, next, claim and recover and listed under skipped, lint names the expired Lease and run at-roadmap reindex for a file older than its record, and the contract, tracker doc and architecture/CLAUDE.md say so; reviewers should look at Claims.Frontier (new skipped component, next --claim no longer re-releases through claimNow), Writes.toolFieldEdits and Checks now taking a Clock.; waiting for review
- 2026-12-04T11:36:36.350763400Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0086
- 2026-12-09T13:30:20.336258600Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
