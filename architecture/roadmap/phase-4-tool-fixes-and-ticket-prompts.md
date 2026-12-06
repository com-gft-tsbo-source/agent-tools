# P4 — Tool fixes and ticket Prompts

**Status**: done. Reviewed by the human on 2026-12-06 ([P4 review](reviews/phase-4-review.md)), all outcomes as proposed. Fixed in P4: finding 1 by the human (PLAN-0002 approved, PLAN-0001 superseded); 2, 4, 5 and 6 in T-0098 (README's Tools table, the Preflight Pin and Lease in `CONTEXT.md`, the new parts of `doc` and `common` in `tools/CLAUDE.md`, the two open tickets given a phase). Deferred to [P6](phase-6-the-new-tools.md): finding 3, through [A Run on at-doc writes](../../roadmap/ticket/TICKET-0141-a-run-on-at-doc-writes.md): Done when 5 holds for tickets, and a Task's own Run changing an input Document still makes its Pin stale. Given to [P5](phase-5-stages-and-dialogues.md): [Angle brackets escaped as HTML entities in JSON output](../../roadmap/ticket/TICKET-0140-angle-brackets-escaped-as-html-entities.md) (6). Choices accepted at the review: `next` names a glob wait by its glob, as `start` and `show` do (7); `tools/CLAUDE.md` links Detail tickets, being this repository's development guide (8); the later-Group check on create and update looks only at Tasks' `depends-on` (9); `at-doc item` works on lists of objects only (10); five redirect stubs for the old phase paths, not two (11); a withdrawn Detail ticket sends its Task to one more Preflight (12); `CLAUDE.md`'s environment section stays Windows-only (13). No Task was added after [Detailing P4](../../roadmap/ticket/TICKET-0139-detailing-p4.md). The tickets raised during P4 are TICKET-0140 (after T-0079) and TICKET-0141 (in T-0091's Preflight).

**Goal**: the existing Tools close the gaps the P2b and P3 reviews left and the small tickets P3b was to decide, and `at-template` renders a Prompt for a ticket; the Transformation Plan follows the new phase list.

Formerly part of P3b, which [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md) split into P4, P5, P6 and P9: all CLI Tools are built with their features first, the prompts and real Agent Runs after them. The first of the Tools phases; [P5](phase-5-stages-and-dialogues.md) follows.

**Scope (outline)**: the supersede of the Transformation Plan for the new Group list; the deferred findings of the [P2b review](reviews/phase-2b-review.md) (5, 7, 9) and the [P3 review](reviews/phase-3-review.md) (6, 18, 21, 23); the tickets [Releasing an expired Lease over a hand edit](../../roadmap/ticket/TICKET-0119-releasing-an-expired-lease-over-a-hand-e.md), [Adding one input with refine](../../roadmap/ticket/TICKET-0133-adding-one-input-with-refine.md), [A Detail ticket naming a Task as a precondition](../../roadmap/ticket/TICKET-0134-a-detail-ticket-naming-a-task-as-a-preco.md), [A Task's own writes and its Preflight Pin](../../roadmap/ticket/TICKET-0137-a-task-s-own-writes-and-its-preflight-pi.md), [A Group for open points](../../roadmap/ticket/TICKET-0094-a-group-for-open-points.md) and [Sources after create](../../roadmap/ticket/TICKET-0102-sources-after-create.md); `at-template render --ticket` with the ticket field `template` and the defaults `ticket/<kind>` by name, per [Re-scoping P3 and P5 to the Roadmap](../../roadmap/ticket/TICKET-0061-re-scoping-p3-and-p5-to-the-roadmap.md) item 7 (the templates come with P9).

## Deliverables

Group `p4` (G-0005), detailed in [Detailing P4](../../roadmap/ticket/TICKET-0139-detailing-p4.md).

1. **The Transformation Plan** (TICKET-0138 item 5): the successor of PLAN-0001 with the Groups `p2` … `p13`, approved.
2. **Expired Leases over a hand edit** (0119, P2b finding 7): the automatic release skips such a ticket and reports it; `lint` names it and names `reindex` for a revision below the index's record.
3. **`at-task lint` and `next`** (P2b finding 9, P3 finding 18): a `LintReport` with counts; a glob wait named as such.
4. **One input at a time** (0133): `--input` and `--remove-input` on `refine` and `update`.
5. **The Preflight Pin** (0134, 0137): Detail tickets naming the Task in its `refs`; changes by the Task's own Runs ignored.
6. **`--reopen-to`** (P3 finding 6) on `at-task review submit` and `at-review create`.
7. **Citations** (TICKET-0138 item 6, P3 finding 23): no tickets in the contracts, no Detail tickets in javadoc.
8. **The Backlog** (0094): the lint warning and the term in `CONTEXT.md`.
9. **Sources after create** (0102), as the human decides the ticket.
10. **Ticket Prompts**: the ticket field `template`, `at-template render`, `which` and `lint` with `--ticket`.

## Done when

1. The successor of PLAN-0001 is approved and lists `p2` … `p13`, each linked to its phase file.
2. `frontier`, `next`, `claim` and `recover` leave a hand-edited ticket with an expired Lease claimed and report it; `at-roadmap lint` reports it, and names `reindex` where the index is ahead.
3. `at-task lint` prints counts like `at-doc lint`; `next` names a glob wait `input <name> matches …`.
4. `refine` and `update` add, replace and remove one input by flag.
5. A new Detail ticket naming an `open` Task sends it to `draft`; a Task's own Run changing its input does not.
6. `--reopen-to draft` on both commands sends the Task to `draft`.
7. No contract contains `TICKET-`, checked by a test.
8. `at-task lint` warns on a `depends-on` into a disabled Group; `CONTEXT.md` defines Backlog.
9. TICKET-0102 is resolved and built as decided.
10. `at-template render --ticket` renders a ticket's `template` or its kind's default and refuses a Detail ticket.
11. `mvn verify` is green; README's Tools table and `CONTEXT.md` match the commands and terms.

Reviewed as [Reviewing a phase](../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides: a reviewer Task checks these items into `reviews/phase-4-review.md`, the human decides each finding, and a closing Task records the outcome here.
