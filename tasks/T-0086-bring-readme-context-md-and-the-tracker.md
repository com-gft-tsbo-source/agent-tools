---
id: T-01M8Y59YJ9TMWPWXSS6RM8RN39
handle: T-0086
type: task
title: Bring README, CONTEXT.md and the tracker doc up to P3
status: draft
revision: 1
created: 2026-12-03T14:35:31.815753300Z
updated: 2026-12-03T14:35:31.815753300Z
author: agent:meta
refs:
  - id: T-01M8S4EP5B25EPNHTNS1NMJ1H9
    rel: depends-on
    handle: T-0077
group: p3
role: meta
template: work-on-task
review: human
labels:
  - no-code
inputs:
  - name: review
    glob: architecture/roadmap/reviews/phase-3-review.md
  - name: decisions
    glob: docs/review-report/REVIEW-0079-*.md
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: tickets
    glob: roadmap/ticket/TICKET-{0080,0116,0120,0121,0123,0124,0127,0128,0129,0130,0132,0135}-*.md
outputs:
  - path: architecture/README.md
  - path: CONTEXT.md
  - path: docs/agents/issue-tracker.md
rework: 0
attempts: 0
blockers: []
---
Fix findings 1, 2 and 11 of the P3 review (input `review`), decided as proposed in REVIEW-0079 (input `decisions`). Change no code; read the commands from `dist/bin/at-<tool> --help` after `mvn verify`.

## Scope

1. **README's Tools table** (finding 1, Drift rows 1-2), `architecture/README.md`: the `task` row gains `preflight`, `refine`, `create --no-preflight`, `update --preflight none`, `--awaits` and the Stage in `list`, and loses `reopen-to` as a command (it is a Review Report field, set through `at-review create --field reopen-to=draft`); the `roadmap` row gains the kind `detail` with `--tasks`, "Details" in `show`, "Detailed by" in `ticket show` and `ticket update --kind detail`; the `review` row gains the approval on submit of [Faster approvals with at-review](roadmap/ticket/TICKET-0123-faster-approvals-with-at-review.md). Keep each row as terse as the others.
2. **`CONTEXT.md`** (finding 2, Drift rows 3-7): update Preflight (the default for every Task with a prompt, only the human omits it), Detailing (it is the Task's Preflight), History (one line grammar for every store, with operation and class `content | lifecycle`), Ready Task (no unresolved ticket that concerns it), Blocker (it stops the line until the human triages it, ADR-0010), Agent Command (Prompt Templates may also hand a `! at-…` command to the human, TICKET-0130) and Pin (the Preflight Pin is a frontmatter field). Which of Preflight Pin, Preflight Run, Preflight Prompt, Execute Run, ticket wait (`awaits`), two-phase stop, `awaiting-approval` and `waiting-for-human` become entries of their own is the human's choice, settled in this Task's Preflight; the P3 tickets said "No new term", so record the choice in the Task's History. Word every entry from the ticket that decides it (input `tickets`).
3. **The tracker doc** (finding 11, Drift row 10), `docs/agents/issue-tracker.md` line 33: `ticket update` also takes `--map`, `--kind`, `--driver`, `--ref` and `--tasks`, and turns a resolved grilling ticket into a Detail ticket with `--kind detail --tasks` ([Detailing T-0076](roadmap/ticket/TICKET-0135-detailing-t-0076-migrating-resolved-tick.md)); one line.

Findings 7, 10, 12 and 16 (`VISION.md`, `CLAUDE.md`, the phase file, the open tickets) belong to T-0078, not to this Task.

## History

- 2026-12-03T14:35:31.748032300Z r1 agent:meta create content — created
