---
id: TICKET-01M8VFED6GV3QYFKPX4RN6T65F
handle: TICKET-0127
type: ticket
title: 'Detailing T-0069: the draft model'
status: resolved
revision: 3
created: 2026-12-02T13:35:00.331597400Z
updated: 2026-12-02T13:35:19.930768800Z
author: agent:meta
refs:
  - id: MAP-01M8EGSPXXMSVVK48PCXY8FCFW
    rel: part-of
    handle: MAP-0001
kind: grilling
gist: 'Detailing T-0069: state `draft` ranked first, `stage` optional (absent is execute),
  `preflight` moves to T-0070, `next`''s `waiting-for-human` list replaces `in-review`
  and `waiting`.'
resolved: 2026-12-02T13:35:19.919062900Z
---
# Detailing T-0069: the draft model

## Question

How T-0069 builds the draft model of TICKET-0080, TICKET-0033 item 3, TICKET-0120 and TICKET-0121 in at-task where they and TICKET-0122 leave the implementation open, and what of it T-0070 and T-0073 rely on.

## Resolution

Grilled with the human on 2026-12-02 (Task T-0069, purpose detail; not recorded, as a Task's session is not). Details the Tasks T-0069, T-0070 and T-0073 of Group `p3`. Like [Detailing T-0068](TICKET-0126-detailing-t-0068-the-kind-detail.md), this is a `grilling` ticket "Detailing …" as the Detail step of `CLAUDE.md` still says, and T-0076 migrates it with the others. It pins down the implementation of [Drafts and Consult Levels](TICKET-0080-drafts-and-consult-levels.md) items 2, 4, 14 and 17, [Preflight and Quality check](TICKET-0033-preflight-and-quality-check.md) item 3, [Enforcing Preflight and ticket waits in at-task](TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 7, [The Preflight in P3: existing Tasks and the block](TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) and [Detailing P3](TICKET-0122-detailing-p3.md) item 8, without amending them. The points that concern T-0069 alone are in its description.

1. **The derived `state` of a draft** is `draft`, with a rank of its own before `waiting`, `ready`, `blocked` and `open`; an open Blocker still derives `blocked`. In T-0069 no Task has a Preflight, so no draft is Ready. T-0070 lets a draft with a Preflight derive `ready` or `waiting` under the rules of an `open` Task, shown with its Stage (`ready · preflight`).
2. **`stage` is an optional frontmatter field** with the values `preflight | execute`; absent, it reads as `execute`, and existing Tasks are not migrated. Every move into `draft` writes `stage: preflight` (`create --draft`, `redo --to draft`, a Review Report with `reopen-to: draft`, later `preflight` and the stale Pin); `approve` writes `stage: execute`. `show` and JSON print it.
3. **The human command `preflight`** is built by T-0070, not T-0069: before the Preflight block exists it could only refuse. T-0070 builds it with its success path, a `done` Task's dependants waiting again included.
4. **`next` when nothing is Ready** emits `waiting-for-human: [{task, kind, reason}]` with the kinds `draft` (without a Preflight), `awaiting-approval`, `in-review` and `blocked`; the list replaces the lists `in-review` and `waiting` of today's exit 10, and `disabled-groups` stays. Drafts whose predecessors are not done are not listed. The stop on an open Blocker keeps its shape (`blockers`) until the two-phase stop of T-0073, so the kind `blocked` exists but does not occur yet; T-0073 adds the kind `awaits` with the reason `awaits TICKET-NNNN (open)` to the same list. Exit 11 only once no draft, no `in-review` and no `open` Task is left. `ready` behaves the same.

## History

- 2026-12-02T13:35:00.258015800Z r1 agent:meta ticket create content — created
- 2026-12-02T13:35:18.877114800Z r2 agent:meta [open → claimed] claim lifecycle — claimed
- 2026-12-02T13:35:19.922606800Z r3 agent:meta [claimed → resolved] ticket resolve content — resolved
