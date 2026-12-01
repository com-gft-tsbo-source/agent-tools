---
id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
handle: TICKET-0120
type: ticket
title: Enforcing Preflight and ticket waits in at-task
status: resolved
revision: 3
created: 2026-12-01T14:44:10.003151500Z
updated: 2026-12-01T15:12:35.181398600Z
author: agent:griller
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
  - id: TICKET-01M8EGSPY9MJTFNGB1TJADWJX5
    rel: amends
    handle: TICKET-0033
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: amends
    handle: TICKET-0080
  - id: TICKET-01M8RFVY276DMGAE0M21N6MGQG
    rel: amends
    handle: TICKET-0116
  - id: TICKET-01M8RQ6HJ51173NXFXFV0P1C3X
    rel: amends
    handle: TICKET-0117
kind: grilling
gist: Every Task with a prompt gets a Preflight (only the human omits it, approve
  no longer skips it); it runs again when a content History entry or a glob match
  changes what it pinned; History lines become machine-readable (content | lifecycle);
  at-task skips and refuses a Task while a ticket that concerns it is unresolved,
  the Preflight sets awaits; P3 builds this, the rest of P3 becomes P3b.
resolved: 2026-12-01T15:12:35.174490100Z
---
# Enforcing Preflight and ticket waits in at-task

## Question

Raised by the human after closing P2b. Two goals: (1) `at-task` forces the Preflight of a Task to be processed, and a change to a Task's preconditions forces the Preflight again; (2) a Task of the Task List is not processed while an unresolved ticket would provide input to it. Settle how, against [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md), [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md), [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) and [One next across Tasks and tickets](TICKET-0117-one-next-across-tasks-and-tickets.md), which the resolution amends where it changes them.

## Resolution

Grilled with the human on 2026-12-01; the rounds are in the History. Amends [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) (items 2, 4, 8), [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) (item 2), [An uninterrupted Task List](TICKET-0116-an-uninterrupted-task-list.md) (item 8) and [One next across Tasks and tickets](TICKET-0117-one-next-across-tasks-and-tickets.md) (items 1, 2); builds on [Shared pieces for the roadmap store](TICKET-0093-shared-pieces-for-the-roadmap-store.md) (History in `common`) and [Pinning what a ref was read at](TICKET-0083-pinning-what-a-ref-was-read-at.md) without changing them. No new term. Built in the new P3; the rest of today's P3 becomes P3b (item 12).

1. **A Preflight for every Task**: every Task with a prompt gets a Preflight by default, with the built-in template `preflight-task`; Command, Update and callable Tasks still refuse it, Instance Tasks take their Loop's. A Task or Group may set the block's `template`, `role` and `approve`, not remove it. Such a Task is created as `draft`.
2. **Omitting it**: only the human omits a Task's Preflight, with `at-task create --no-preflight` or `at-task update --preflight none`, recorded in the Task (`preflight: none`) and shown by `show`; neither is an Agent Command. Turning it on again puts an `open` Task into `draft`. No Group omits it for its Tasks.
3. **`approve` no longer skips it**: `approve` only confirms a Preflight that ran (`awaiting-approval`); it releases no `draft`. A human who wants a Task through fast sets `approve: agent`.
4. **What counts as a precondition**: the Task's own fields (`description`, `inputs`, `outputs`, `depends-on`, `vars`, also as changed through its Group's `vars` and `defaults`); the input Documents and tickets the Task names by Handle or matches by glob, and the set of those matches; the resolution of a ticket that concerns the Task (item 8). Plain files are not counted. A mere status change (`submit`, `approve`, `claim`, a `log` entry) is no change.
5. **The Preflight Pin**: at its end the Preflight pins the revisions of the Task and of its input Documents and tickets, and the set of glob matches. A newer revision is a change only if a History entry written since the Pin is of class `content` (item 6); a new or vanished glob match is one. Changes the Preflight makes through `refine` lie within its own Pin.
6. **A machine-readable History**: the History line in `common` gets a fixed structure for every store, written and parsed by the Tool: revision, author, transition `[a ? b]`, operation, class `content | lifecycle` and the changed fields, then the free message, e.g. `- <ts> r7 agent:meta update content {description, inputs} — <message>`. The class follows from the operation, not the wording: `start`, `finish`, `approve`, `submit`, `claim`, `release`, `log`, `review submit` and Blockers are `lifecycle`; `update`, `revise`, `refine`, a re-rendering `group update` and `ticket resolve` (it writes the Resolution) are `content`. Old entries are not migrated; an entry without the marker counts as `content`.
7. **Where it is checked, and the states**: `at-task next` and `start` check the Pin of an `open` Task and move it to `draft` when stale; an `update` of a precondition field moves an `open` Task to `draft` at once. `in-progress`, `in-review` and `done` stay untouched; the human command `preflight` still works on `done`. Needing a Preflight, first or again, is `draft` with `stage: preflight`; running it is `in-progress · preflight`; then `awaiting-approval` where the Task changed under `approve: human`; through, `open` with `stage: execute`. No new status.
8. **A ticket wait in `at-task`**: a ticket concerns a not-done Task when an open Blocker of the Task names it, an input glob of the Task matches it, or the Task has an `awaits` ref to it. While such a ticket is unresolved (not resolved, ruled out or withdrawn), `at-task next` skips the Task and `start` refuses it (exit 5); its dependants wait through `depends-on`. It is the Task's readiness, as a Blocker's, not an edge between the stores, and it stops nothing else. `at-task` reads the ticket's status through `at-roadmap resolve`, never writes it. No deadlock can arise, since no ticket waits on a Task (`depends-on` targets only tickets and Maps). An `awaits` ref stays after its ticket is decided, as a record that `show` marks as decided.
9. **The Preflight finds the waits**: it looks through the Map's open tickets for any that would provide input to the Task and sets `awaits` to each through `refine`; the human may set or remove `awaits` at triage. A Preflight that set an `awaits` stops: the Task is no longer ready. The ticket's resolution is a content change, so the Task's next hand-out runs the Preflight again; that replaces the Detailing of 0116 item 8.
10. **One session**: `at-template render --task` follows the state: a Task that needs a Preflight gets the `preflight-task` Prompt, which grills the human only on what the Preflight finds (open points, contradictions with the code or tickets, missing inputs or outputs, tickets that would provide input) and, once through, continues with the Task's own Prompt, included in it. `at-task start` on such a Task starts the Preflight Run. Preflight and Execute stay two Runs in one session: the Agent finishes the Preflight Run, then starts the Execute Run. Under `approve: human` the human runs `! at-task approve <task> --revision n` at the end of the grilling, and the Agent goes on.
11. **The ADR**: the successor of [ADR 0009](../../docs/adr/ADR-0009-deciding-is-kept-apart-from-implementing.md) that 0116 and 0117 call for is written in P3 and covers this ticket: `at-task` may read a ticket's status, never write it or draw a blocking edge, with the deadlock argument of item 8; "`at-task` reads nothing of the roadmap store" goes in as a Considered Option. ADR 0009 stays approved until then.
12. **P3 split into P3 and P3b**: P3 ([phase-3-preflight-and-waits.md](../../architecture/roadmap/phase-3-preflight-and-waits.md)) is the `at-task` side, buildable without prompt-runner: items 1–11, the Stages' Preflight part of 0033, the drafts of 0080, all of 0116, the `awaits` of 0117, the successors of ADR 0003 and ADR 0009. Until prompt-runner exists a human starts the Run as "Work on T-NNNN" does today. P3b keeps the path [phase-3-analysis-and-authoring.md](../../architecture/roadmap/phase-3-analysis-and-authoring.md) so existing links stay valid, and takes the rest: prompt-runner with Stages, `at-prompt-runner next`, the Quality check, `consult`/`dialogue`/`resume`, `workspace`, the Fact Base and the analyst templates, the deferrals of the P2b review, [Re-scoping P3 and P5 to the Roadmap](TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) (which now blocks P3b's detailing) and the open tickets 0055, 0094, 0102, 0103 and 0119. README's rows for prompt-runner and workspace and the Map's "(P3)" fog move to P3b. The next step is "Detail P3": Group `p3` with its Tasks.

## History

- 2026-12-01T14:44:09.937243800Z r1 agent:griller — created
- 2026-12-01T14:44:14.781281400Z agent:griller — Round 1: Q1 Where the session is recorded — this open grilling ticket on MAP-0001, no blockers, unclaimed during the session, the human resolves it.
- 2026-12-01T14:52:06.660632800Z agent:griller — Round 2: Q2 A Preflight for every Task — the default for every Task with a prompt, omittable by a CLI option; Q3 approve no longer skips the Preflight — yes; Q4 What counts as a precondition — Task fields, input Document/ticket changes, a resolved concerning ticket, not plain files; a mere status change (e.g. in-review to approved) must not trigger a Preflight; Q5 Where the change is detected — Pin at Preflight end, checked at next/start, update moves an open Task to draft; Q6 A real block in at-task — yes, check contradictions with earlier decisions; Q7 Preflight finds tickets and sets awaits through refine — yes; Q8 When it is built — split P3 into P3 (these concerns) and P3b (the rest of today's P3).
- 2026-12-01T14:59:13.727736500Z agent:griller — Round 3: Q9 How at-task learns about the ticket — (A) at-task reads ticket status through at-roadmap resolve at next/start for all three concerns rules, ADR 0009 successor; Q10 Omitting the Preflight — create --no-preflight / update --preflight none, human only, recorded in the Task, no Group-level omission; Q11 Status change does not trigger — human asks about an alternative: on a newer revision, read the History for what the change modified (open); Q12 Split — agreed, plus: the command that hands the Task to an Agent returns the Preflight Prompt when a Preflight is required, telling it to continue with the Task after grilling the user.
- 2026-12-01T15:05:41.381620800Z agent:griller — Round 4: Q13 History instead of a fingerprint — yes, Pin revisions, content/lifecycle marker set by the Tool per operation; human asks whether all History entries could be made machine-readable (open); Q14 render and start follow the state, Preflight Prompt chains into the Task's Prompt — yes, plus: a second or later Preflight sets the Task back to draft, or to a state of its own if draft causes problems; Q15 grill only on own findings, stop on an awaits — yes; Q16 approval in session — the human runs ! at-task approve; Q17 two Runs in one session — yes.
- 2026-12-01T15:08:31.462461500Z agent:griller — Round 5: Q18 Machine-readable History — a structured line in common for every store (revision, author, transition, operation, class, fields, message), no migration, unmarked entries count as content; Q19 States for a repeated Preflight — draft with stage preflight, in-progress · preflight while running, awaiting-approval, open with stage execute; only open Tasks return to draft automatically; Q20 The set of glob matches is part of the Pin — yes; Q21 awaits stays as a record after the ticket is resolved, ruled out or withdrawn — yes.
- 2026-12-01T15:09:49.033523800Z agent:griller — Round 6: Q22 The resolution amends 0033, 0080, 0116 and 0117, builds on 0093, no new term; Q23 One successor of ADR 0009 written in P3, nothing changed now; Q24 Phase files in the same change: phase-3 rewritten to the new P3 scope as phase-3-preflight-and-waits.md, new phase-3b-analysis-and-authoring.md with the rest, README rows and the Map's fog to P3b, branch p3/plan-preflight-and-waits with a PR; next step Detail P3.
- 2026-12-01T15:10:31.630538900Z agent:griller — Closing: the human confirmed the shared understanding after round 6; no points parked; resolved by agent:meta as decided.
- 2026-12-01T15:12:25.506607700Z agent:meta — After closing: the human chose that P3b keeps the path phase-3-analysis-and-authoring.md and the new P3 goes into phase-3-preflight-and-waits.md, so existing links stay valid (Q24 refined).
- 2026-12-01T15:12:27.464922500Z r2 agent:meta [open → claimed] — claimed
- 2026-12-01T15:12:35.176502800Z r3 agent:meta [claimed → resolved] — resolved
