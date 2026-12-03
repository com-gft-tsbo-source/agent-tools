# P3 — Preflight and ticket waits

**Goal**: no Task is worked on preconditions that no longer hold: every Task with a prompt passes a Preflight before its work and again after its preconditions changed, and a Task waits on its own while a ticket that concerns it is undecided, without stopping the line. Built on the `at-task` side, without prompt-runner; the rest of the former P3 is [P3b](phase-3-analysis-and-authoring.md). Decided in [Enforcing Preflight and ticket waits in at-task](../../roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md).

**Scope (outline)**:

**Preflight** (per [Preflight and Quality check](../../roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) and [Drafts and Consult Levels](../../roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md), as amended by 0120): a Preflight for every Task with a prompt, created as `draft`, the human's `create --no-preflight` and `update --preflight none`; the field `stage`, status `awaiting-approval`, Agent Command `refine`, human commands `approve` (no longer releasing a draft without its Preflight) and `preflight`, `redo`/`reopen --to`, `reopen-to` on a Review Report; the Preflight Pin of the Task's revision, its input Documents and tickets and the set of glob matches, checked by `next` and `start`, an `update` of a precondition moving an `open` Task to `draft`; template `preflight-task`, `render --task` and `start` following the state, the Preflight Prompt grilling only on its findings and chaining into the Task's Prompt, two Runs in one session; `list` showing the Stage.

**A machine-readable History** (0120 item 6): the History line in `common` gets a fixed structure for every store (revision, author, transition, operation, class `content | lifecycle`, changed fields, message), each Tool marking its operations; old entries stay, an unmarked one counts as `content`.

**Ticket waits** (per [An uninterrupted Task List](../../roadmap/ticket/TICKET-0116-an-uninterrupted-task-list.md) and [One next across Tasks and tickets](../../roadmap/ticket/TICKET-0117-one-next-across-tasks-and-tickets.md), as amended by 0120): the Task ref `awaits` to a ticket, set by the Preflight through `refine` or by the human at triage and kept as a record once its ticket is decided; `at-task next` skipping and `start` refusing a Task while a ticket that concerns it (a Blocker naming it, an input glob matching it, `awaits`) is unresolved, read through `at-roadmap resolve`; the two-phase stop of 0116 item 8; the ticket kind `detail` with the field `tasks`, the rel `details` ("Detailed by") and the section "Details" of `at-roadmap show`; the grilling skill proposing a level (Task, detail, decision) per question; the Detail step in `CLAUDE.md` and the template `work-on-task` on `detail`; last, the migration of the Detailing tickets that hold implementation detail only.

**ADRs**: a successor of [ADR 0003](../../docs/adr/ADR-0003-a-single-open-blocker-stops-all-processi.md) for the two-phase stop, and one successor of [ADR 0009](../../docs/adr/ADR-0009-deciding-is-kept-apart-from-implementing.md) covering 0116, 0117 and 0120: `at-task` may read a ticket's status, never write it or draw a blocking edge.

**Not in P3** (in [P3b](phase-3-analysis-and-authoring.md)): prompt-runner and `at-prompt-runner next`, the Quality check, `consult`, `dialogue` and `resume`, `workspace`, the Fact Base, the analyst and author templates. Until prompt-runner exists, a human starts each Run as "Work on T-NNNN" does today.

## Deliverables

Group `p3`, detailed in [Detailing P3](../../roadmap/ticket/TICKET-0122-detailing-p3.md) and [The Preflight in P3: existing Tasks and the block](../../roadmap/ticket/TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md).

1. **Two ADRs** (0120 item 11, 0116 item 8): the successor of ADR 0003 for the two-phase stop, and one successor of ADR 0009 covering 0116, 0117 and 0120.
2. **A machine-readable History** (0120 item 6): the structured History line in `common`, written and parsed by `History`; `task` and `roadmap` mark every operation with its class; imported History is marked `import content`.
3. **The kind `detail`** (0116 items 4, 5): `tasks`, the rel `details`, the section "Details" of `at-roadmap show`, "Detailed by" in `ticket show`.
4. **The draft model** (0080 items 2, 4–6, 14, 17 and 0033 item 3, as amended by 0120 and 0121): status `draft`, field `stage`, status `awaiting-approval`, human commands `approve` and `preflight`, `create --draft`, `redo --to`, `reopen-to` on a Review Report, the `waiting-for-human` list and the order of `state`.
5. **The Preflight** (0120 items 1–3, 7, 10, 0033 items 2–4, 9, as amended by 0121): the block `{template, role, approve}`, the human's `--no-preflight` and `--preflight none`, the Agent Command `refine`, the end of a Preflight Run, `list` showing the Stage; the default for every Task with a prompt, resolved when the Task is read.
6. **The Preflight Pin** (0120 items 4, 5, 7): the field `preflight-pin`, checked by `next` and `start`; an `update` of a precondition moving an `open` Task to `draft`.
7. **The template `preflight-task`** (0120 item 10, 0033 item 8): `render --task` and `start` following the state, the Preflight Prompt chaining into the Task's Prompt, two Runs in one session.
8. **Ticket waits** (0120 items 8, 9, 0116 item 8): the ref `awaits`, `next` skipping and `start` refusing a Task while a ticket that concerns it is unresolved, the two-phase stop, the Preflight setting `awaits`.
9. **Grilling and Detailing on `detail`** (0116 items 9–11): the grilling skill proposing a level per question; the Detail step in `CLAUDE.md`, `work-on-task` and `preflight-task` on the kind `detail`; the migration of the Detailing tickets that hold implementation detail only.
10. **Status and Stage as one value** (0132, amending 0033 items 3 and 9, 0120 item 7 and 0127 item 2): one value of the Task domain as the only writer of `status` and `stage`; the Stage implied by the status and stored only for `in-progress`; files off the rule read the derived Stage, `lint` reports them, the next write repairs them; `list` showing the Stage of the current or next Run, a due Preflight on an `open` Task included. Built before the Detailing of P3b.

## Done when

1. Both ADR successors are approved in `docs/adr/`.
2. New History lines of `task` and `roadmap` carry operation and class; old unmarked lines still parse and count as `content`.
3. `at-roadmap` creates, lists and shows Detail tickets as 0116 items 4 and 5 decide; the frontier and `next` leave them out.
4. A Task with a Preflight is created as `draft`, handed out for its Preflight Run, and ends it in `open` or `awaiting-approval`; `approve`, `preflight`, `redo --to`, `reopen-to` and `refine` behave as 0080, 0120 and 0121 decide; only the human omits a Preflight.
5. A content change of a Task, of an input Document or ticket, or a new glob match sends an `open` Task back to `draft`; a lifecycle change does not.
6. `render --task` gives a Task in `draft` the `preflight-task` Prompt with the Task's own Prompt included; T-0073 to T-0079 of this repository went through the Preflight.
7. A Task waited on a ticket by itself while `next` handed out the rest, and was released after the ticket was resolved; `next` lists such Tasks in `waiting-for-human` (exit 10).
8. The grilling skill passes `scripts/skills/check.sh`; `CLAUDE.md`'s Detail step and the templates name the kind `detail`; `at-roadmap show MAP-0001` lists the migrated Detailing tickets under "Details" and `at-roadmap lint` is clean.
9. Only the Task-domain value writes `status` and `stage`; a Task stores `stage` only while `in-progress`; `lint` reports a leftover `stage` such as T-0073's, and the next write of such a Task removes it; `list` shows `· preflight` for an `open` Task whose Pin is stale or missing.
10. `mvn verify` is green; README's Tools table lists the new commands; `CONTEXT.md` matches the terms used.

Reviewed as [Reviewing a phase](../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides: a reviewer Task checks these items into `reviews/phase-3-review.md`, the human decides each finding, and a closing Task records the outcome here.
