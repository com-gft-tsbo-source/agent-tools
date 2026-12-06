# P5 — Stages and Dialogues

**Goal**: `at-task` knows every Stage of a Task and every way a Task waits for the human: the Quality check after the Execute Run, and Dialogues that never stop the line.

Formerly part of P3b, which [Tools first: renumbering the phases after P3](../../roadmap/ticket/TICKET-0138-tools-first-renumbering-the-phases-after.md) split into P4, P5, P6 and P9. Built on the `at-task` side, as P3 built the Preflight; the prompt-runner that runs each Stage as its own Run comes with [P6](phase-6-the-new-tools.md), the templates `quality-check-*` and `dialogue/consult` with [P9](phase-9-prompts-and-running-agents.md).

**Stages** (per [Preflight and Quality check](../../roadmap/ticket/TICKET-0033-preflight-and-quality-check.md); the Preflight, `stage`, `awaiting-approval`, `refine`, `approve` and `preflight` came with P3): Tasks with an optional `quality-check` block (Group defaults), human command `quality-check`; Finding Kind `quality-check`. The field `always` of the Preflight block, built together with the Quality check's ([The Preflight in P3: existing Tasks and the block](../../roadmap/ticket/TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) item 2); how a start from `open` is read once a Quality check can follow the Execute Run ([Task status and Stage as one value](../../roadmap/ticket/TICKET-0132-task-status-and-stage-as-one-value.md) item 5); `awaiting-human` and the Quality check, a manual check's return included, join the one value of status and Stage under its rule (0132 item 7).

**Dialogues** (per [Drafts and Consult Levels](../../roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md), with [Planned dialogues with the human](../../roadmap/ticket/TICKET-0057-planned-dialogues-with-the-human.md); its drafts came with P3): status `awaiting-human`, which never stops the line; the field `consult` with Consult Levels per Stage; Agent Commands `consult`, `dialogue` and `resume` (also a human command), the consult limit; `awaiting-human` joins `next`'s `waiting-for-human` list, which P3 built; the optional Blocker answer.

**To add detail**: build `awaiting-human`, `consult`, `dialogue` and `resume` on P3's Preflight per 0057 as amended by 0080; the `severity` of the Finding Kind `quality-check`, without an `at-finding` ([A Finding Executable](../../roadmap/ticket/TICKET-0055-a-finding-executable.md) is decided in [P8](phase-8-analysis-at-scale-tools.md)); which Run outcome the prompt-runner records for `consult` is left to P6. The grilling skill's recording of rounds through `at-task dialogue` and the rest of the `prototype` skill ([Detailing P2b](../../roadmap/ticket/TICKET-0076-detailing-p2b.md)) are prompt material for P9. Decide [Angle brackets escaped as HTML entities in JSON output](../../roadmap/ticket/TICKET-0140-angle-brackets-escaped-as-html-entities.md), an errand on every Tool's JSON output, given to P5 by the [P4 review](reviews/phase-4-review.md) (finding 6).

## Deliverables

Group `p5` (G-0006), detailed in [Detailing P5](../../roadmap/ticket/TICKET-0143-detailing-p5.md), with the gaps it met decided in [Stages and Dialogues in the one value](../../roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md).

1. **The Quality-check block** (0033 item 2): Group defaults, refusals, inheritance; `always` on both blocks; the Finding Kind `quality-check` with `severity`.
2. **The Quality-check Stage** (0142 items 1 and 2): `open · quality-check` after Execute, errors as rework, notes going on; the Preflight's `always`.
3. **`at-task quality-check`** (0033 item 7, 0142 item 4): the human command with `check-return`.
4. **Consult Levels** (0080 item 7): the field `consult`, unchangeable by `refine`.
5. **`consult` and `dialogue`** (0080 items 8 and 9, 0142 items 3 and 5): `awaiting-human`, the `## Dialogue` section, the consult limit, `required`.
6. **`resume` and the waiting human** (0080 items 10, 11, 13–15, 17): `resume`, `cancel` and `redo` on `awaiting-human`, `waiting-for-human`, a minimal built-in `dialogue/consult`.
7. **The optional Blocker answer** (0080 item 16).
8. **Plain angle brackets in JSON** (TICKET-0140, decided: no defect): a regression test.

## Done when

1. A `quality-check` block, with `always` on both blocks, is accepted, inherited and refused as decided; `list` shows `Q`; a `quality-check` Finding with an unknown severity is refused.
2. After Execute a Task with a due Quality check goes to `open · quality-check`; errors send it back to Execute with `rework` + 1, notes let it go on; the start's History names the Stage; a Preflight with `always: true` sends rework to `draft`.
3. `at-task quality-check` on `in-review` or `done` returns there with notes, reopens with errors, and leaves the dependants ready meanwhile.
4. `consult` levels come from defaults and Group defaults, are refused where decided, and `refine` cannot change them.
5. `consult` moves a Task to `awaiting-human` with its Stage, refused by level, condition and limit; `dialogue` appends rounds, with or without a `consult`; `required` refuses the end of a Stage without an entry.
6. `resume` returns to `draft` or `open`; `next` lists an `awaiting-human` Task in `waiting-for-human` and hands out the rest; `render --task` renders `dialogue/consult` for it.
7. `blocker resolve` works without `--answer`, and nothing of the Blocker reaches the next Prompt.
8. A test shows JSON output keeps `<`, `>` and `&` as they are.
9. `mvn verify` is green; README's Tools table, `CONTEXT.md` and the contracts match the commands and terms.

Reviewed as [Reviewing a phase](../../roadmap/ticket/TICKET-0070-reviewing-a-phase.md) decides: a reviewer Task checks these items into `reviews/phase-5-review.md`, the human decides each finding, and a closing Task records the outcome here.
