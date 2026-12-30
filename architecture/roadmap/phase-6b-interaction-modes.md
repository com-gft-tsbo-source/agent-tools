# P6b — Interaction Modes

**Goal**: the human chooses how much the work on Tasks and Groups involves them, from every question to none, and sees afterwards which decisions were theirs.

**Status**: done. Reviewed by the human on 2026-12-30 ([P6b review](reviews/phase-6b-review.md), REVIEW-0150), all outcomes as proposed. Fixed in P6b: findings 1, 2 and 5 to 9 in T-0149 (PLAN-0004 superseded by PLAN-0005 with the Group `p6b`; the review Run, the Agent's steps in Parallel Mode and [TICKET-0196](../../roadmap/ticket/TICKET-0196-the-human-s-report-after-an-agent-s-appr.md) in P7's phase file; README's directory tree; the tickets settled while building named here; the Interaction Modes in VISION, P9 and P10; the setup skill's tracker doc); 4 by the human, who made the CI check `verify` required for a merge; 11 in the fix Task T-0155 (REVIEW-0151). Windows: the human's `mvn verify` at `8971a7e` failed in one test, which expected the Linux form of a command; after T-0155 it is green. Deferred to [P7](phase-7-orchestration-tools.md): finding 3, no Agent has worked without the human yet. Choices accepted at the review: the Detail tickets of P6b carry no marks (10); five Tasks were added during the phase, three of them for the build (12). Added after [Detailing P6b](../../roadmap/ticket/TICKET-0185-detailing-p6b.md): the Tasks T-0150 to T-0155.

Inserted between P6 and P7 as P2b and P5b were, nothing renumbered, by [Interaction Modes](../../roadmap/ticket/TICKET-0183-interaction-modes.md), which holds the rules. It comes before P7 so that P7 can already be worked in the new modes. P6b itself is worked in the way before it.

**Scope (outline)**:
- **The mode in `at-task`** (items 1 to 4): `co-work`, `supported` and `automatic`; the config default, the change on a Group or Task, the mode that applies and its source in the output, its effect on approval and review.
- **Special Tasks** (items 8, 9): the field that names a Group's detailing, review and closing and the sessions on the Map.
- **Without the human** (items 5 to 7): the skill `detailing`, the Preflight Prompt by mode, the review by a second Agent, the mark `user` or `agent` on each decision, decision tickets marked as the Agent's in `at-roadmap show`.
- **A whole Group** (items 10, 11): `at-task next` limited to a Group; `at-prompt-runner next` shows the next Group to create.
- **This repository** (items 4, 12): the keywords and the branch rule in `CLAUDE.md`.

**Detailed** in [Detailing P6b](../../roadmap/ticket/TICKET-0185-detailing-p6b.md) (the cut, the order, the Prompts, the keywords), with the decisions in [Interaction Modes in the Tools](../../roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md): the names of the command and the fields, the Agent's approval and review, the marks, `at-task next` for a Group, the next Group in `at-prompt-runner next`, the Prompt `review-task`. The Prompts of a headless Run stay with P9 ([The Task Prompts in a headless Run](../../roadmap/ticket/TICKET-0166-the-task-prompts-in-a-headless-run.md)); the review Run of the loop goes to P7.

**Settled while building**, besides the tickets named under "Deliverables": [TICKET-0186](../../roadmap/ticket/TICKET-0186-detailing-what-interaction-shows.md), [TICKET-0188](../../roadmap/ticket/TICKET-0188-detailing-the-mode-of-a-run.md) and [TICKET-0190](../../roadmap/ticket/TICKET-0190-detailing-which-reviews-an-agent-does.md) detail 0184; [TICKET-0187](../../roadmap/ticket/TICKET-0187-consult-levels-without-the-human.md) (Consult Levels without the human), [TICKET-0189](../../roadmap/ticket/TICKET-0189-marks-checked-when-a-detail-ticket-is-re.md) (the marks checked when a Detail ticket is resolved) and [TICKET-0191](../../roadmap/ticket/TICKET-0191-a-transformation-plan-next-cannot-read.md) (a Transformation Plan `next` cannot read) amend it; [TICKET-0193](../../roadmap/ticket/TICKET-0193-clarifications-in-a-grilling-session.md) has a grilling session record a Task's decisions as Clarifications.

**Closing**: PLAN-0005 supersedes the Transformation Plan PLAN-0004 for the Group `p6b`.

**Next**: [P7](phase-7-orchestration-tools.md), whose loop may take over working through a Group (item 10).

## Deliverables

Group `p6b` (G-0009), each Task depending on the one before; its first Task is Detail P6b (T-0138), its last are the review (T-0148) and the closing (T-0149), for which Detail P7 (T-0136, in `p7`) waits. "0183" and "0184" are the two tickets above.

1. **The Interaction Mode in `at-task`** (T-0139, 0183 items 1 to 3 and 8, 0184 items 1 to 3 and 5): `workmode`, `task.interaction-mode`, the fields `interaction-mode` and `task-type`, the mode that applies with its source; `at-workspace init` seeds its Detail Task as `group-detail`.
2. **Approval and review by mode** (T-0140, 0183 items 1 and 4, 0184 items 4, 6 and 7): the Run's mode, `approve` by the Agent as a formality, `review submit` by a second Agent.
3. **Marks on Tasks** (T-0141, 0183 item 7, 0184 item 8): `log --decided-by --session`, `show`, `progress`.
4. **Marks on tickets** (T-0142, 0183 items 5 and 7, 0184 item 9): `session` and `decided-by` in `at-roadmap`.
5. **`at-task next --group`** and the Agent steps (T-0143, 0183 item 10, 0184 items 10 and 11).
6. **The next Group in `at-prompt-runner next`** (T-0144, 0183 item 11, 0184 items 12 and 13), with the successor of ADR 0012.
7. **The skill `detailing` and the Prompts by mode** (T-0145, 0183 items 5, 6 and 9, 0184 item 15).
8. **The Prompt `review-task`** (T-0146, 0184 item 14).
9. **The keywords and the branch rule in `CLAUDE.md`** (T-0147, 0183 items 4, 10 and 12).
10. **Clarifications in the Task file** (T-0150, [TICKET-0192](../../roadmap/ticket/TICKET-0192-clarifications-in-the-task-file.md)), added during the phase and built between 7 and 8: the decisions of a Task as question, answer and reason in a section of its own.
11. **The full build in CI** (T-0151, [TICKET-0194](../../roadmap/ticket/TICKET-0194-building-and-testing-while-working-on-a.md) items 2 to 4), added during the phase and built after 10: `mvn verify` on every PR and on `main`, and the rules on building that rely on it.
12. **A faster Maven build** (T-0152, [TICKET-0194](../../roadmap/ticket/TICKET-0194-building-and-testing-while-working-on-a.md) item 5), added during the phase and built between 11 and 8: parallel tests and modules, measured, no test dropped.
13. **Each contract loaded once per JVM** (T-0153, [TICKET-0195](../../roadmap/ticket/TICKET-0195-loading-each-contract-once-per-jvm.md) items 1 to 5), added during the phase and built between 12 and 8: faster Tools and tests.
14. **The build settings measured again** (T-0154, [TICKET-0195](../../roadmap/ticket/TICKET-0195-loading-each-contract-once-per-jvm.md) item 6), added during the phase: a Task the human releases in an evening, for which only the closing (T-0149) waits.

## Done when

1. `at-task workmode` sets and clears the mode on a Task and a Group; `show`, `list` and the Group views give the mode that applies and its source: Task before Group before config, `co-work` without any.
2. A mode change triggers no Preflight and does not affect the Run in progress; an Agent without `--reason` is refused.
3. Under `automatic`, and under `supported` for an ordinary Task, an Agent takes a Task from draft to `done`, including `approve` and a second Agent's Review Report; in `co-work` both are refused as before; `review: none` stays `none`.
4. `task-type` marks the special Tasks; `supported` keeps the human for `group-detail`, `group-review` and `group-close`, a `roadmap` Task is always `co-work`, and a Group's mode never applies to a Task that details another Group.
5. Changes requested above the rework limit raise a Blocker in every mode.
6. Every recorded decision shows `user` or `agent` and `grilling` or `detailing`, on Tasks and Detail tickets; `at-roadmap show` marks the Agent's decision tickets.
7. `at-task next --group` stays within its Group with exits 0, 10, 11 and 14, and hands out approvals and reviews an Agent can do.
8. `at-prompt-runner next` shows the next Group of the approved Transformation Plan before the rest of the frontier; the successor of ADR 0012 is approved.
9. The Preflight and Task Prompts render for each mode and `task-type`, `review-task` renders for an `in-review` Task an Agent reviews, and the skill `detailing` refuses a ticket or a Map.
10. `CLAUDE.md` has the five keywords, how a Group is run and the branch rule.
11. `mvn verify` is green; README, `CONTEXT.md` and the contracts match the commands and terms.
12. Every decision a Preflight settles, with the human or without them, and every one an Execute Run makes without the human, is in the Task's `## Clarifications` with question, answer and mark, and with the reason when an Agent decided alone; `refine` and `update` keep the section.
13. CI runs the full `mvn verify` on every PR and on `main`; `tools/CLAUDE.md` says when a Task needs the full build.
14. The full build is measurably faster with as many tests as before; `tools/CLAUDE.md` has the times before and after.
15. A Tool call and a test JVM load each contract once; an invalid one is still reported on every call.
16. `tools/CLAUDE.md` has the times of the build settings measured again after 15, before the phase is closed.

Reviewed as [Reviewing a phase](../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides: a reviewer Task checks these items into `reviews/phase-6b-review.md`, the human decides each finding, and a closing Task records the outcome here.
