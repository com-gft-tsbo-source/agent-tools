---
id: T-01M8S4E3E8EKT41A1AC63NMN5T
handle: T-0070
type: task
title: Add the Preflight block and refine to at-task
status: done
revision: 6
created: 2026-12-01T15:44:07.129882200Z
updated: 2026-12-02T14:41:36.370754100Z
author: agent:meta
refs:
  - id: T-01M8S4BCAE4BWZCGY1B28AGWSG
    rel: depends-on
    handle: T-0069
group: p3
role: coder
template: work-on-task
review: human
inputs:
  - name: phase
    glob: architecture/roadmap/phase-3-preflight-and-waits.md
  - name: detailing
    glob: roadmap/ticket/TICKET-0122-*.md
  - name: detailing-draft
    glob: roadmap/ticket/TICKET-0127-*.md
  - name: detailing-preflight
    glob: roadmap/ticket/TICKET-0128-*.md
  - name: preflight-in-p3
    glob: roadmap/ticket/TICKET-0121-*.md
  - name: decision
    glob: roadmap/ticket/TICKET-0120-*.md
  - name: drafts
    glob: roadmap/ticket/TICKET-0080-*.md
  - name: stages
    glob: roadmap/ticket/TICKET-0033-*.md
outputs:
  - path: types/task.schema.json
  - path: tools/task/src/main/resources/openapi.yaml
rework: 0
attempts: 0
blockers: []
---
Build the Preflight block and its Run on the state model of T-0069, as [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 1 to 3, 7 and 10 and [Preflight and Quality check](roadmap/ticket/TICKET-0033-preflight-and-quality-check.md) items 2 to 4, 6 and 9 decide, as amended by the decision ticket on the Preflight in P3 (input `preflight-in-p3`). [Detailing T-0069](roadmap/ticket/TICKET-0127-detailing-t-0069-the-draft-model.md) (input `detailing-draft`) says what T-0069 built and left to this Task; [Detailing T-0070](roadmap/ticket/TICKET-0128-detailing-t-0070-the-preflight-block-and.md) (input `detailing-preflight`) pins down how the block resolves, who may omit it, `refine` and the Preflight Run. Build on `Planning` (create, update, `typedDefaults`, `refuseDraft`), `Transitions` (`start`, `finish`, `approve`, `toDraft`, `waitingForHuman`), `Redo`, `TaskHistory`, `Iteration` and `ReadModel`.

- **The block** `preflight: {template, role, approve: agent | human}` on a Task, a Loop and in a Group's `defaults`, resolved field by field as 0128 item 1 says (Task, Group, built-in `preflight-task` and `human`; `role` falls back to the Task's). No `always` in P3. A Task or Group may set the fields, not remove the block; `preflight: none` in `defaults` is exit 5. Command, Update and callable Tasks and Sets refuse it on create (exit 5). A Loop may carry the block or `preflight: none`; each Instance Task copies it on expansion and starts as `draft` when it has a block.
- **Setting and omitting it** (human only, 0128 item 2): `create --no-preflight` wins over the Task's and the Group's block and records `preflight: none`, also with `--draft`. `update` takes `preflight: {…}` in its body, merged field by field, and `--preflight none`; both only while the Task is `open` or `draft` (exit 5 otherwise). Turning the block on moves an `open` Task to `draft` with `stage: preflight`; a `draft` without a Preflight stays `draft` and now has one. `--preflight none` leaves a `draft` in `draft`; the human releases it with `approve` (0121 item 3). `show` prints `preflight: none`.
- **The default, held back**: the decision ticket makes the Preflight the default of every Task with a prompt, resolved when the Task is read. This Task switches it on only for Tasks that carry a block explicitly (their own, their Group's `defaults` or their Loop's); T-0072 switches it on for every Task with a prompt once its template exists. A Task with a block is created as `draft` with `stage: preflight`.
- **Handing out**: a draft with a Preflight is Ready under the rules of an `open` Task and derives `ready` or `waiting` instead of `draft` (0127 item 1); `next` hands it out and `start` starts the Preflight Run (`in-progress` with `stage: preflight`). `approve` refuses a draft that has a Preflight (exit 5), and `next`'s `waiting-for-human` list does not name it.
- **The Run machinery** (0128 item 5): a start from `draft` is a Preflight start; `TaskHistory`'s first start and round start and the `enriched` snapshot count only Execute starts. A failed, aborted, expired or released Preflight Run and a `blocker add` during it return the Task to `draft` with `stage: preflight`. A successful Preflight resets `attempts` to 0.
- **Human command `preflight <task> --revision n [--reason]`** (0080 item 4, 0127 item 3; no `x-agent`, refused to an Agent): moves an `open` or `done` Task that has a Preflight to `draft` with `stage: preflight`; anything else exit 5. On `done` it reuses the walk of `redo`: the Task goes to `draft`, its `done` and `in-review` dependants reopen to `open` transitively, `attempts` and `rework` go to 0 and `agent-approval` is removed. History operation `preflight`, class `lifecycle`, message `preflight: <reason>`. No `--dry-run`.
- **Agent Command `refine <task> --revision n`** (0128 item 3): the body form of `update`, limited to `description`, `inputs`, `outputs` and `vars` (other fields exit 2), only while its Task is `in-progress` with `stage: preflight` (exit 5 otherwise); a `refine` that changes nothing writes nothing. History operation `refine`, class `content`, with the changed fields.
- **The end of a Preflight Run**: `finish` with `stage: preflight` checks no outputs and moves the Task to `awaiting-approval` when a `refine` entry was written since the Run's `start` under `approve: human`, otherwise to `open` with `stage: execute` (0128 item 4). The Pin it also writes comes with T-0071.
- **Human only, enforced** (0128 item 2): `create --no-preflight`, `update --preflight none`, `preflight` and the existing `approve` are refused with exit 5 when the caller acts as an Agent (`InvocationContext.actsAsAgent()`).
- **Display**: `list` and `find --format md` append the Stage to `state` when it is not Execute (`ready · preflight`, `waiting · preflight`, `in-progress · preflight`; a draft without a Preflight stays `draft`), and a new column `stages` shows `P` for a Task with a Preflight, empty otherwise. `list --help` explains the column and the suffix. JSON carries the resolved full block and `stage`.

Tests: CLI tests through CliHarness in a scratch Workspace (extend `DraftsCliTest` or add a `PreflightCliTest`): create with the Task's, the Group's and a Loop's block, with `--no-preflight` and without a block; the resolved block in `show`; the refusals on Command, Update, callable Tasks, Sets and `preflight: none` in `defaults`; `update` turning the block on and off; the human-only refusals under an Agent author; `preflight` on `open` and `done` (dependants waiting again) and its refusals; `refine` inside and outside a Preflight Run and with a foreign field; both ends of a Preflight Run and `approve` after one; a failed and a blocked Preflight Run back in `draft`; the output checks of the following Execute Run; the `list` and `find --format md` output and `list --help`.

## History

- 2026-12-01T15:44:07.094840000Z r1 agent:meta — created
- 2026-12-02T13:36:44.408263300Z r2 agent:meta update content {description, inputs} — updated
- 2026-12-02T14:19:33.143337200Z r3 agent:meta update content {inputs, outputs, description} — updated
- 2026-12-02T14:23:19.113240200Z r4 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-02T14:39:33.878036700Z agent:coder log lifecycle — Built the Preflight block (Task, Group defaults, Loop), --no-preflight and --preflight none (human only), refine, the Preflight Run (start from draft, finish without output checks, back to draft otherwise), the command preflight, approve refusing drafts with a Preflight and Agents, and the stages column; PreflightCliTest (33 tests), TaskHistoryTest, MarkdownListCliTest adjusted; mvn verify green.
- 2026-12-02T14:39:37.400922900Z r5 agent:coder [in-progress → in-review] finish lifecycle — finished: Preflight block, refine, preflight and the Preflight Run built test-first; review also domain/Preflight.java, Transitions.backToStage and finishPreflight, Redo.preflight, TaskHistory.isExecuteStart, the shared defs.schema.json preflight def, approve now refused to an Agent, and that a filter cannot reach preflight.approve (anyOf reads as text); find --format md has no Tasks, so only list shows the Stage.; waiting for review
- 2026-12-02T14:41:36.361334500Z r6 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0070
