---
id: T-01M8S4E95854PZPNZSMTSR8ARG
handle: T-0072
type: task
title: Write the preflight-task template and render it by state
status: done
revision: 6
created: 2026-12-01T15:44:12.991664300Z
updated: 2026-12-03T07:56:19.870713100Z
author: agent:meta
refs:
  - id: T-01M8S4E6ASXJM6W9870AEQJ2TX
    rel: depends-on
    handle: T-0071
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: preflight-in-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
  - name: execute-template
    glob: prompts/work-on-task.md
  - name: detailing-preflight
    glob: roadmap/ticket/TICKET-0128-*.md
  - name: hand-offs
    glob: roadmap/ticket/TICKET-0130-*.md
  - name: detailing-template
    glob: roadmap/ticket/TICKET-0131-*.md
outputs:
  - path: prompts/preflight-task.md
  - path: CLAUDE.md
  - path: tools/CLAUDE.md
rework: 0
attempts: 0
blockers: []
---
Write the built-in template `preflight-task` and let the Prompt follow the Task's state, as [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) item 10 and [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) item 8 decide; [Detailing T-0072](roadmap/ticket/TICKET-0131-detailing-t-0072-the-preflight-task-temp.md) pins down the rendering, the data and the default, [Human hand-offs in Prompt Templates](roadmap/ticket/TICKET-0130-human-hand-offs-in-prompt-templates.md) the approve hint. Build on T-0070 and T-0071: `domain/Preflight`, `PreflightPins`, `Transitions` (`start` from `draft`, `finishPreflight`, `approve`), `ReadModel.promptData` and the port `TaskPrompts`.

- **`at-template render --task` by Stage** (0131 items 1 to 3): `PromptData` returns the Stage's template and role; `.task` gains `revision`, `stage` and the resolved `preflight` block. The Preflight Prompt renders for a Task with a Preflight that is `draft` or `in-progress` with `stage: preflight`, or `open` with a missing or stale Pin (checked read-only, nothing written); every other state, `awaiting-approval` included, renders the Task's `template`. For the Preflight Stage `render` first renders the Task's `template` with the same data and hands the text to the Preflight template as `.execute`; the `{role}` placeholder takes the block's role. `--stage preflight|execute` overrides the choice; `--stage preflight` on a Task without a Preflight is refused (exit 5), `--stage` without `--task` is a usage error (exit 2). `which --task` follows the same rule.
- **Lint** (0130): `at-template lint` accepts a human command written as a hand-off, a backticked `! at-<tool> <command>`, and still rejects a human command anywhere else.
- **`prompts/preflight-task.md`**, codebase-agnostic, lint-clean, frontmatter `agent-commands` with Agent Commands only. The Agent starts the Preflight Run (`at-task start`), checks the Task against its inputs, the tickets and the code it touches (open points, contradictions with the code or tickets, missing inputs or outputs) and grills the human only on what it finds, following the skill `agent-tools-core:grilling` with the Task as subject, purpose "preflight" and the Task's inputs and the code as its frame. It changes the Task with `refine` and records decisions with `log`. When it finds nothing, it logs in one line what it checked and goes on without a human turn. A point the human cannot settle in the session becomes an open ticket (`at-roadmap ticket create`) and `at-task blocker add`, which returns the Task to `draft` with `stage: preflight`. Then it finishes the Preflight Run. Only under `approve: human` and only when it refined the Task, it asks the human to run `! at-task approve <task> --revision <n>` (the revision after its last `refine`). Then it starts the Execute Run with `at-task start`; if that is refused, it stops and names the human commands that send the Task back (`at-task preflight`, `at-task redo --to draft`). It continues with the Task's own Prompt, included from `.execute`; if it refined the Task, it renders the Prompt again with `at-template render --task <task>` and follows that one instead. Finding tickets and setting `awaits` is not part of this Task; T-0073 adds that step.
- **Last step: switch the default on** (0131 item 4, 0121 item 1): one domain helper says whether a Task has a prompt (type `task`, no `command`, no `update`) and replaces the inlined checks; a Task has a Preflight when it has a prompt and no `preflight: none`. `create` makes such a Task a `draft` with `stage: preflight`, Loop instances get the default block, `show` and JSON print the resolved default block. CLI tests whose subject is not the Preflight create their Tasks with `--no-preflight` through their helpers; `--draft` Tasks without a Preflight become `--draft --no-preflight`; `aTaskWithoutABlockHasNoPreflightYet` turns into its opposite.
- **Docs**: the "Work on T-NNNN" paragraph of `CLAUDE.md` says that `render` prints the Prompt of the Task's current Stage, a Preflight Prompt with the Task's own Prompt included when a Preflight is due. The at-template paragraph of `tools/CLAUDE.md` gets the Stage choice and `--stage`. `CONTEXT.md` stays.

Tests: rendering tests of `preflight-task` (the Task's Prompt included, the approve hint only under `approve: human`); lint tests (the `!` hand-off accepted, a bare human command still rejected, the shipped `prompts/` lint-clean); CLI tests that `render --task`, `which --task` and `--stage` follow the state (`draft`, `in-progress` with `stage: preflight`, `open` without a Pin, `awaiting-approval`, `open` with `stage: execute`), that `start` follows it, that the default applies to Tasks without a block, and that `next` hands out an `open` Task without a block or Pin behind a done predecessor as `draft` with `stage: preflight` and `stale: ["no Pin"]`. Since T-0072 is done only after the human's review, ask in the finish summary to run `at-task next` on this repository after approving it: it should hand out T-0073 for a Preflight.

## History

- 2026-12-01T15:44:12.946470900Z r1 agent:meta — created
- 2026-12-02T14:19:47.068230400Z r2 agent:meta update content {inputs} — updated
- 2026-12-02T15:42:13.784017700Z r3 agent:meta update content {inputs, outputs, description} — updated
- 2026-12-02T15:46:32.819007800Z r4 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-03T07:36:48.739125200Z agent:coder log lifecycle — Built render by Stage (--stage, .execute, task.revision/stage/preflight), the lint hand-off form, prompts/preflight-task.md and the Preflight default; task and template tests green
- 2026-12-03T07:41:15.879108000Z r5 agent:coder [in-progress → in-review] finish lifecycle — finished: Built render by Stage with --stage and the included Execute Prompt, the lint hand-off form, prompts/preflight-task.md and the Preflight default for every Task with a prompt; reviewer: the refused-start hint names approve or update (preflight and redo --to draft do not apply to awaiting-approval), the WithoutPreflight test helper, and after approving run at-task next, which should hand out T-0073 for a Preflight.; waiting for review
- 2026-12-03T07:56:19.870713100Z r6 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0072
