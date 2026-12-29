---
id: T-01MB138QEDQ1WM5MSEH4DB8EZK
handle: T-0139
type: task
title: The Interaction Mode in at-task
status: done
revision: 8
created: 2026-12-29T14:29:01.521487616Z
updated: 2026-12-29T16:11:07.501019569Z
author: agent:meta
refs:
  - id: T-01MB11W1Q6AQYWS752QG0P7FTZ
    rel: depends-on
    handle: T-0138
  - id: TICKET-01MB11TTR21NY39YYHSMY6AF4D
    rel: input
    handle: TICKET-0183
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB136VH736HVNZFVGG5B98CH
    rel: input
    handle: TICKET-0184
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: input
    handle: TICKET-0185
    via:
      - glob
    pins:
      preflight:
        revision: 4
  - id: TICKET-01M8EGSPY1J6GFH9ZEFGKX4NDA
    rel: input
    handle: TICKET-0007
    via:
      - glob
    pins:
      preflight:
        revision: 1
  - id: TICKET-01MAZ8V3KQY7M03RZM96ZR2EZV
    rel: input
    handle: TICKET-0170
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: input
    handle: TICKET-0186
    via:
      - glob
    pins:
      preflight:
        revision: 3
  - id: TICKET-01MB13708DT6HEVWF4RXSRSEJE
    rel: detailed-by
    handle: TICKET-0185
    pins:
      preflight:
        revision: 4
  - id: TICKET-01MB15C27JWC6X84SFDFQAM22G
    rel: detailed-by
    handle: TICKET-0186
    pins:
      preflight:
        revision: 3
group: p6b
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-6b-interaction-modes.md
  - name: modes
    glob: roadmap/ticket/TICKET-0183-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0184-*.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0185-*.md
  - name: model
    glob: roadmap/ticket/TICKET-0007-*.md
  - name: init
    glob: roadmap/ticket/TICKET-0170-*.md
  - name: shown
    glob: roadmap/ticket/TICKET-0186-*.md
outputs:
  - path: types/task.schema.json
  - path: types/group.schema.json
  - path: tools/task/src/main/resources/openapi.yaml
  - path: architecture/README.md
rework: 0
attempts: 0
blockers: []
preflight-validation:
  revision: 4
  policy: v2
---
Store, set and show the Interaction Mode; its effect on approval and review is the next Task's. The rules are [Interaction Modes](roadmap/ticket/TICKET-0183-interaction-modes.md) (input `modes`) and [Interaction Modes in the Tools](roadmap/ticket/TICKET-0184-interaction-modes-in-the-tools.md) (input `decision`); [Detailing P6b](roadmap/ticket/TICKET-0185-detailing-p6b.md) (input `detailing`) says what the Tasks around it do; [Detailing what interaction shows](roadmap/ticket/TICKET-0186-detailing-what-interaction-shows.md) (input `shown`) pins down the values shown.

- `at-task workmode` as `decision` item 1, for a Task and a Group; an Agent without `--reason` is refused. A `done` or `cancelled` Task is refused (exit 5), and so is a Group that has Tasks, Sets or Loops of which all are done or cancelled, until a new one is added; a Group without any, or a disabled one, is accepted. A Set or a Loop is refused (exit 2). Setting the mode already set, or clearing where none is, writes nothing.
- The config key `task.interaction-mode` (`co-work` when absent; any other value than the three is refused) and the field `interaction-mode` in `types/task.schema.json` and `types/group.schema.json` (items 2 and 5: kept when done).
- The field `task-type` (item 3) on `create` and `update`, for any Task but no Set, Loop or Loop step; never rendered. `update` changes it only while the Task is open or a draft, `null` removes it. Neither it nor `interaction-mode` is accepted as a Group default. The `lint` warning about two Tasks of a Group with the same `group-…` value leaves out cancelled Tasks and those that detail another Group.
- The mode that applies, `interaction: {mode, source}` and on a Task also `human` (input `shown`), in `show`, `list`, `group show`, `group list`, JSON, Filter Expressions and the data `at-template` gets: the Task before its Group before the config; a `roadmap` Task is always `co-work`. Filters take `interaction.mode`, `interaction.source` and, for Tasks, `interaction.human`; `list --format md` gets a column `mode/source`, filled for Tasks only. Sets and Loops have no `interaction`.
- A mode set on a Group never applies to a Task that details another Group (`modes` item 9). That is a `group-detail` Task that depends on a Task of its own Group, as the last Tasks of older Groups did; for it the Group is skipped, and its own mode or the config applies. No field names the Group it details.
- A Group gets a History that works, since `workmode` writes one there: the Prompts of its Tasks get its description without the History, `group update --description` keeps the History, and `group show` prints it as `history`. This also repairs what `reorder` on a Group does today.
- Neither `workmode` nor the fields count as a precondition: no Preflight Pin becomes stale by them.
- `at-workspace init` gives the Detail Task it seeds the `task-type` `group-detail` (input `init`).

Builds on the Task model (input `model`). Tests: `CliHarness` tests for setting, clearing, precedence and source, the refusal of an Agent without `--reason`, no new Preflight, the refusals above, the older detailing Task, the filters and the column, the History of a Group (in `group show`, after `group update`, not in a Prompt), and the field kept through `done` and `redo`; a test of `at-workspace init`. README's `task` and `workspace` rows and `CONTEXT.md` follow.

## History

- 2026-12-29T14:29:01.477809181Z r1 agent:meta create content — created
- 2026-12-29T14:53:06.580717993Z r2 agent:coder [draft → in-progress] start lifecycle — started
- 2026-12-29T15:05:52.710323775Z r3 agent:coder refine content {description, inputs} — refined
- 2026-12-29T15:05:55.343296363Z agent:coder log lifecycle — Preflight decision: a group-detail Task that depends on a Task of its own Group details another Group; the Group's mode is skipped for it, no new field.
- 2026-12-29T15:05:58.565017611Z agent:coder log lifecycle — Preflight decision: interaction shows the mode as set, a derived human on Tasks, and co-work with source task on a roadmap Task (TICKET-0186).
- 2026-12-29T15:06:01.783955594Z agent:coder log lifecycle — Preflight decision: the History of a Group is kept by group update, shown by group show and left out of the Prompts.
- 2026-12-29T15:06:04.988729389Z agent:coder log lifecycle — Preflight decision (changed by the human): workmode refuses a done or cancelled Task and a Group whose Tasks are all done or cancelled, until a new Task is added; Sets and Loops are refused; no change writes nothing.
- 2026-12-29T15:06:08.245906449Z agent:coder log lifecycle — Preflight decision: task-type on any Task, not on Sets, Loops, Loop steps or as a Group default; update only while open or a draft, null removes it; lint leaves out cancelled Tasks and those detailing another Group.
- 2026-12-29T15:06:11.539770962Z agent:coder log lifecycle — Preflight decision: filters interaction.mode, .source and .human; list gets the column mode/source.
- 2026-12-29T15:06:16.797872353Z r4 agent:coder [in-progress → awaiting-approval] finish lifecycle — finished the Preflight: The Preflight settled six open points with the human: the older detailing Task, what interaction shows (TICKET-0186), the History of Groups, what workmode refuses, where task-type is allowed, and filters with the list column.; waiting for approval
- 2026-12-29T15:12:11.236196112Z r5 human:brunko [awaiting-approval → open] approve lifecycle — approved
- 2026-12-29T15:12:29.860722402Z r6 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-29T15:21:10.992213654Z agent:coder log lifecycle — Built workmode, interaction, task-type, the Group History fixes and the init seed test-first; focused tests green, README, CONTEXT.md and tools/CLAUDE.md follow
- 2026-12-29T15:40:01.792235200Z agent:coder log lifecycle — mvn verify green; workmode, list, group list and show checked with the built launchers in a scratch Workspace
- 2026-12-29T15:40:06.995023628Z r7 agent:coder [in-progress → in-review] finish lifecycle — finished: at-task has the Interaction Mode: workmode, task.interaction-mode, interaction in every view, filter and Prompt, and task-type with its lint warning; a reviewer should also look at the History of Groups (kept by group update, out of the Prompts), the new column mode/source in list, task-type as a flag of update beside null in the body, and TaskType.detailsAnotherGroup.; waiting for review
- 2026-12-29T16:11:07.500350439Z r8 human:brunko [in-review → done] review submit lifecycle — approved in REVIEW-0136
