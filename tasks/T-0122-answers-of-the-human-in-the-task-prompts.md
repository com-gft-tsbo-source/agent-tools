---
id: T-01M9TAKVNTF0GF9TGNGS2WB9RF
handle: T-0122
type: task
title: Answers of the human in the Task Prompts
status: done
revision: 8
created: 2026-12-14T13:07:03.503099000Z
updated: 2026-12-14T14:06:37.915320200Z
author: agent:meta
refs:
  - id: T-01M9TAKP4DAT5BB4TJVC7HYCTC
    rel: depends-on
    handle: T-0121
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: input
    handle: TICKET-0156
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M9AE6KYED6Z8X9Y1J22QWMYQ
    rel: input
    handle: TICKET-0146
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8EGSPYG09AYKC45B6VTXV1E
    rel: input
    handle: TICKET-0080
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPYF49SB59CX1QFG9WJP
    rel: input
    handle: TICKET-0057
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: input
    handle: TICKET-0007
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01M9TAEXCDT3X9KXX0P9BZHCDQ
    rel: detailed-by
    handle: TICKET-0156
    pins:
      preflight:
        revision: 4
group: p6
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6-the-new-tools.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0156-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0146-*.md
  - name: consult-levels
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: dialogues
    glob: roadmap/ticket/TICKET-0057-*.md
  - name: task-model
    glob: roadmap/ticket/TICKET-0007-*.md
outputs:
  - path: prompts/_partials/human-answers.md
  - path: prompts/work-on-task.md
  - path: prompts/preflight-task.md
  - path: prompts/dialogue/consult.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 2 of the phase file (input `phase`): the answers of the human reach the Prompt, as [Answered Blockers and Dialogue Decisions in the Task Prompts](roadmap/ticket/TICKET-0146-answered-blockers-in-the-task-prompts.md) (input `decision`) decides, on the data of [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) and [Planned dialogues with the human](roadmap/ticket/TICKET-0057-planned-dialogues-with-the-human.md) (inputs `consult-levels`, `dialogues`); [Task model](roadmap/ticket/TICKET-0007-task-model.md) (input `task-model`) promises the answer is part of the next Prompt.

- A built-in, codebase-agnostic partial `prompts/_partials/human-answers.md` renders the Task's answered Blockers (question and answer) and the Decisions of each of its Dialogues; it renders nothing when there are none.
- `work-on-task`, `preflight-task` and `dialogue/consult` include it, so every later Prompt shows them as long as the Task's data keeps them.
- The optional answer is read with `index . "answer"`; an open Blocker is not shown.
- Test the rendered Prompts with `at-template render --task` on scratch Tasks with and without answered Blockers and Dialogue Decisions.

Settled in the Preflight:

- **Only the outermost Prompt shows the answers.** The Preflight Prompt embeds the Execute Prompt (`execute`) and `dialogue/consult` embeds the Stage's Prompt (`consulted.prompt`), so the answers would otherwise appear two or three times. `at-template` (`TemplateModule`) marks every embedded render with a data key (e.g. `embedded: true`), and the partial renders nothing when it is set; all three templates still include the partial. Cover the marker with a test in `tools/template`.
- **Only decided Dialogue entries** are shown: each entry with Decisions as `D<n> (<stage>)` and its Decisions text; resumed, abandoned and open entries are left out (`dialogue/consult` shows the open one itself).
- **One section `## Answers of the human`**, with `### Blockers` (each answered Blocker's question, then its answer) and `### Dialogue Decisions`, each subsection only when it has items. It sits in `work-on-task` after the description and "Working in this Group", before "Inputs"; in `preflight-task` before "## 1. Start the Preflight Run"; in `dialogue/consult` after "## 1. Read where the Run stopped", before the open Dialogue entry.

## History

- 2026-12-14T13:07:03.456088300Z r1 agent:meta create content — created
- 2026-12-14T13:48:01.412883200Z r2 agent:meta [draft → in-progress] start lifecycle — started
- 2026-12-14T13:50:25.740864800Z agent:coder log lifecycle — Preflight Q1: the answers render only in the outermost Prompt; at-template marks embedded renders and the partial skips them
- 2026-12-14T13:50:30.678424200Z agent:coder log lifecycle — Preflight Q2: only decided Dialogue entries are shown, as D<n> (<stage>) with their Decisions
- 2026-12-14T13:50:35.026705600Z agent:coder log lifecycle — Preflight Q3: one section 'Answers of the human' with Blockers and Dialogue Decisions; placed before Inputs, before step 1 of the Preflight, after step 1 of consult
- 2026-12-14T13:50:57.569777700Z r3 agent:coder refine content {description} — refined
- 2026-12-14T13:51:12.414712800Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight found that the embedded Execute and Stage Prompts would repeat the answers and left the shown Dialogue entries and the section's place open; settled: outermost Prompt only via a marker at-template sets, decided entries only, one section 'Answers of the human' placed per template.; waiting for approval
- 2026-12-14T13:52:31.163116800Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-14T13:53:00.563581100Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-14T14:04:50.014489800Z agent:coder log lifecycle — Partial human-answers written and included in work-on-task, preflight-task and dialogue/consult; at-template marks embedded renders (embedded: true); HumanAnswersPromptCliTest covers Blockers, Decisions, placement and the single showing; mvn verify green, lint clean
- 2026-12-14T14:04:56.517808900Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Answered Blockers and decided Dialogue entries now render once, in the outermost Prompt, through the partial human-answers; beyond the outputs a reviewer should look at TemplateModule.embedded (the marker on embedded renders) and its variable source in PromptTemplates, and HumanAnswersPromptCliTest; opened TICKET-0158 (sh launcher without a writable TMPDIR, non-blocking); found that MSYS bash started from PowerShell expands @file arguments itself, so --body @file must go through the Bash tool or stdin.; waiting for review
- 2026-12-14T14:06:37.915320200Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0120
