---
id: T-01M96HAPJX9SC09YR0VGY579GN
handle: T-0105
type: task
title: Add resume and list the waiting human
status: done
revision: 9
created: 2026-12-06T20:39:34.753477264Z
updated: 2026-12-09T13:30:20.702088000Z
author: agent:meta
refs:
  - id: T-01M96HAKMT1BC2DA8YQ3EB22E1
    rel: depends-on
    handle: T-0104
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: input
    handle: TICKET-0143
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96H7PXKPS768QN82KAMNM8J
    rel: input
    handle: TICKET-0142
    via:
      - glob
    pins:
      preflight:
        revision: 3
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
  - id: TICKET-01M8XR0XEZQ8FSJNR4J1D6T85A
    rel: input
    handle: TICKET-0132
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M8S10AKQ4X70KABSW5C5P8NY
    rel: input
    handle: TICKET-0120
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01M96HBNKMK3Y6P5APHG0SE4K5
    rel: detailed-by
    handle: TICKET-0143
    pins:
      preflight:
        revision: 3
group: p5
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-5-stages-and-dialogues.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0143-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0142-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: dialogues
    glob: roadmap/ticket/TICKET-0057-*.md
  - name: one-value
    glob: roadmap/ticket/TICKET-0132-*.md
  - name: waits
    glob: roadmap/ticket/TICKET-0120-*.md
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: prompts/dialogue/consult.md
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v1
---
Deliverable 6 of the phase file (input `phase`), [Drafts and Consult Levels](roadmap/ticket/TICKET-0080-drafts-and-consult-levels.md) items 10, 11, 13, 14, 15 and 17 (input `drafts`):

- `at-task resume <task> --revision n [--reason]`, an Agent Command and a human command: refused without a Decisions entry for the open Dialogue unless a human gives `--reason`; the Task returns to `draft` (Preflight) or `open` (Execute) through the one value ([Stages and Dialogues in the one value](roadmap/ticket/TICKET-0142-stages-and-dialogues-in-the-one-value.md) (input `decision`) item 3). No Lease, no attempts.
- `cancel` and `redo` on `awaiting-human`: the open entry stays as a record, History says "Dialogue abandoned", and `resume` is then refused.
- `awaiting-human` never stops the line: only its dependants wait; `next` lists it in `waiting-for-human` (exit 10) with its reason ([Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md), input `waits`); in Filter Expressions it shares the rank of `in-progress`.
- `at-template render --task` renders the built-in `dialogue/consult` for a Task in `awaiting-human`: a minimal, codebase-agnostic template ([Detailing P5](roadmap/ticket/TICKET-0143-detailing-p5.md) (input `detailing`)) carrying the rendered Prompt of the Stage that consulted, the History since the Task entered that Stage, the open Dialogue entry with its progress, and telling the Agent to follow the grilling skill and end with `dialogue --decisions` and `resume`. P9 rewrites it.

Settled in the Preflight:

1. **An entry closed without Decisions**: `cancel` and `redo` on `awaiting-human` append the part `#### Abandoned` (with the reason) to the open entry, a human's `resume --reason` appends `#### Resumed` (with that reason). An entry is open only while it has none of Decisions, Abandoned and Resumed, so a later `dialogue` opens a new entry. `show` and the Prompt data carry both parts as `abandoned` and `resumed`, `""` when absent.
2. **History**: the `cancel` or `redo` line itself says it, its message ending `; Dialogue D<n> abandoned` (e.g. `cancelled: <reason>; Dialogue D2 abandoned`); no second line.
3. **`redo` on `awaiting-human`** reopens the Task as for `done` and `in-review` (to `open`, or `draft` with `--to draft`; `attempts` and `rework` reset; dependants walked as usual); `redo --group` takes the Group's `awaiting-human` Tasks as it takes running ones. `TaskHistory.entersStage` excludes only `resume`'s return from `awaiting-human`, so a `redo` from it enters the Stage anew (0080 item 7).
4. **`resume`** is refused (exit 5) unless the Task is `awaiting-human`; without `--reason` the last Dialogue entry must have Decisions; `--reason` from an Agent is refused (exit 5). It raises the revision, operation `resume`, class `lifecycle`, `[awaiting-human → draft|open]`, message `resumed the Preflight with the Decisions of D<n>` or `resumed the Execute without Decisions: <reason>`.
5. **The `waiting-for-human` entry** of an `awaiting-human` Task is `{task, kind: awaiting-human, stage, dialogue: D<n>, reason}` with the reason `a Dialogue in its <stage> waits for the human: Work on <task>`, listed whatever its predecessors.
6. **The Prompt data of `dialogue/consult`**: `render --task` on `awaiting-human` renders the consulting Stage's template first (for a Preflight the whole Preflight Prompt, Execute included) and hands it on as `.consulted.prompt`, with `.consulted.history` (the History lines since the Task entered the Stage) and `.consulted.entry` (the open entry as a map); the role is the Stage's. `which --task` names `dialogue/consult`; `--stage preflight|execute` still renders that Stage's own Prompt; the Template Search Path overrides `dialogue/consult` as any built-in.
7. **The grilling pointer**: `dialogue/consult` tells the Agent to call the Skill `agent-tools-core:grilling`, as `preflight-task` does; the installation path of 0080 item 10 comes with P9's rewrite.
8. **Docs**: README's Tools table is an output; check `CONTEXT.md` and change it only if a term needs it.

Tests: `resume` with and without Decisions and `--reason` (by an Agent and by a human), from both Stages, `cancel` and `redo` (the Abandoned part, the History message, `resume` refused, a later `dialogue` opening a new entry, the new Stage entry), `next`'s list and exit codes with an `awaiting-human` Task beside ready ones, the `state` order, `render --task` and `which --task` on `awaiting-human`. Run `at-template lint --dir prompts`. Update `CONTEXT.md` where needed, README's Tools table and the contract for what it builds.

## History

- 2026-12-06T20:39:34.716381853Z r1 agent:meta create content — created
- 2026-12-08T07:40:37.146231800Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-08T07:45:58.490755500Z r3 agent:coder refine content {description, outputs} — refined
- 2026-12-08T07:46:02.151613000Z agent:coder log lifecycle — Preflight: an entry closed without Decisions gets #### Abandoned (cancel, redo) or #### Resumed (resume --reason); open only without Decisions, Abandoned and Resumed
- 2026-12-08T07:46:06.299699700Z agent:coder log lifecycle — Preflight: cancel/redo on awaiting-human say '; Dialogue D<n> abandoned' in their own History line
- 2026-12-08T07:46:10.894156000Z agent:coder log lifecycle — Preflight: redo reopens awaiting-human like done/in-review, redo --group takes it; entersStage excludes only resume's return
- 2026-12-08T07:46:15.519291400Z agent:coder log lifecycle — Preflight: resume refused unless awaiting-human, needs Decisions on the last entry without --reason, --reason human only; lifecycle, revision raised
- 2026-12-08T07:46:19.993895600Z agent:coder log lifecycle — Preflight: waiting-for-human entry {task, kind: awaiting-human, stage, dialogue, reason}
- 2026-12-08T07:46:24.650548100Z agent:coder log lifecycle — Preflight: dialogue/consult gets .consulted.prompt, .consulted.history, .consulted.entry; which names it; --stage keeps the Stage's Prompt
- 2026-12-08T07:46:29.653387900Z agent:coder log lifecycle — Preflight: dialogue/consult points to the Skill agent-tools-core:grilling as preflight-task does; P9 brings 0080 item 10's path
- 2026-12-08T07:46:34.243988400Z agent:coder log lifecycle — Preflight: outputs add architecture/README.md; CONTEXT.md changed only if a term needs it
- 2026-12-08T07:46:47.989146300Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: Preflight settled eight open points with the human (closing an entry without Decisions, the abandoned History message, redo on awaiting-human and the Stage entry, resume's checks, the waiting-for-human entry, the dialogue/consult Prompt data, the grilling pointer, outputs) and refined the Task; waiting for approval; waiting for approval
- 2026-12-08T07:49:49.998721700Z r5 human:tsbo [awaiting-approval → open] approve lifecycle — approved
- 2026-12-08T07:50:05.280105400Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-08T08:13:11.136229100Z agent:coder log lifecycle — Built resume (TaskStatus.resume, Transitions.resume), Abandoned/Resumed parts in Dialogue, cancel and redo through TaskListContext.leaving, awaiting-human in next's waiting-for-human, dialogue/consult with PromptData.consulted; entersStage excludes only resume; mvn verify green, at-template lint clean
- 2026-12-08T08:13:16.439206500Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: Added at-task resume, cancel/redo abandoning an open Dialogue, awaiting-human in next's waiting-for-human and the built-in dialogue/consult; reviewer: TaskHistory.entersStage now counts a redo from awaiting-human as a Stage entry, TaskPrompts.PromptData in common gained a consulted component (TemplateModule renders it first), redo also reopens awaiting-human dependants, ConsultDialogueCliTest's helper now uses a real resume; observed beyond the Task: the human's approve printed <task> as &lt;task&gt; in JSON (T-0107/TICKET-0140) and the Preflight finish message repeats '; waiting for approval'; waiting for review
- 2026-12-08T08:16:03.071730100Z r8 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0103
- 2026-12-09T13:30:20.702088000Z r9 human:tsbo migrate lifecycle — moved the Preflight Pin into the refs
