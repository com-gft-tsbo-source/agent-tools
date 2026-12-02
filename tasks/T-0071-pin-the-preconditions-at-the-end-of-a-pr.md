---
id: T-01M8S4E6ASXJM6W9870AEQJ2TX
handle: T-0071
type: task
title: Pin the preconditions at the end of a Preflight
status: done
revision: 7
created: 2026-12-01T15:44:10.101509000Z
updated: 2026-12-02T15:24:23.509337600Z
author: agent:meta
refs:
  - id: T-01M8S4B7C7562EG9WSFV48GY6Z
    rel: depends-on
    handle: T-0067
  - id: T-01M8S4E3E8EKT41A1AC63NMN5T
    rel: depends-on
    handle: T-0070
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
  - name: pins
    glob: roadmap/ticket/TICKET-0083-*.md
  - name: history-detail
    glob: roadmap/ticket/TICKET-0125-*.md
  - name: classes
    glob: roadmap/ticket/TICKET-0124-*.md
  - name: detailing-preflight
    glob: roadmap/ticket/TICKET-0128-*.md
  - name: detailing-pin
    glob: roadmap/ticket/TICKET-0129-*.md
outputs:
  - path: types/task.schema.json
rework: 0
attempts: 0
blockers: []
---
Build the Preflight Pin of [Enforcing Preflight and ticket waits in at-task](roadmap/ticket/TICKET-0120-enforcing-preflight-and-ticket-waits-in.md) items 4, 5 and 7, in the form the Detailing ticket of P3 (input `detailing`) item 4 settles, for the Tasks that [The Preflight in P3](roadmap/ticket/TICKET-0121-the-preflight-in-p3-existing-tasks-and-t.md) item 1 and [Detailing T-0070](roadmap/ticket/TICKET-0128-detailing-t-0070-the-preflight-block-and.md) give a Preflight (`Entry.hasPreflight()`). It builds on the structured History of T-0067 (`History.parsed`, `Entry.isContent()`, `History.since`; an unmarked entry counts as `content`), the `finishPreflight` of T-0070 (`Transitions.java`, whose javadoc already names T-0071) and the shared `References` of `common`. It pins the inputs only: the `awaits` tickets come with T-0073 ([Detailing T-0071](roadmap/ticket/TICKET-0129-detailing-t-0071-the-preflight-pin.md)).

- **The field** `preflight-pin: {revision, refs: {<Handle>: <rev>}, matches: [<Handle>…]}`, a Tool field: written only by `finish` of a Preflight Run, in both of its endings (`open` with `stage: execute` and `awaiting-approval`); in the schema and in `STORE_FIELDS`; refused in the body of `update` and `refine` (exit 2, as `status` is); printed by `show` and JSON as stored, without a computed staleness. `revision` is the revision `finish` itself writes, so the `refine` entries of the Preflight lie within the Pin and a later `approve` (lifecycle) does not count. `redo`, `preflight` and a failed Execute Run leave the Pin as it is.
- **What it pins**: in `refs`, the `revision` of each `id` input (Documents only, as today) and of each Document and ticket an input glob matches; in `matches`, the Handles of those glob matches. A matched file counts when it is an `.md` file whose frontmatter carries `id`, `handle` and `type` and its Handle resolves through `References` to a type owned by `at-doc` or `at-roadmap`; a plain file, a file without that frontmatter, an unknown type, a `missing` resolution and a matched Task are ignored. An `id` input stays a Document; a ticket enters the Pin only through a glob.
- **Stale**, each change named in the form `T-0071 r5→r7 {inputs}`, `TICKET-0122 r3→r5`, `DOC-0004 r2→r4`, `new match TICKET-0130`, `vanished match TICKET-0128`, `no Pin`:
  - the Task: a History entry after the pinned revision that is `content` and names a precondition field (`description`, `inputs`, `outputs`, `depends-on`, `vars`) or has no field list; a `refine` or `group update` entry always counts. An `update` of `title`, `labels`, `display`, `role`, `template`, `review` or `group` alone does not;
  - a Document: its `content-revision` (from `resolve`, falling back to `revision`) is above the pinned revision. Documents write no History;
  - a ticket: its `revision` (from `at-roadmap resolve` through `References`) moved, and its body (`at-roadmap show`, in-process) holds a `content` entry in `History.since(body, pinned)`; a moved ticket with only `lifecycle` entries (`claim`, `log`) is no change;
  - the matches: a new or vanished match, and a pinned ref that no longer resolves;
  - an `open` Task with a Preflight and no Pin (`no Pin`).
- **`next`** checks the Pin of the one Task it would hand out, nothing else. When stale it moves the Task to `draft` with `stage: preflight` and hands it out in the same call as a Preflight; the response carries `stale: [<change>…]`.
- **`start`** on an `open` Task with a Preflight checks the Pin; when stale it moves the Task to `draft` with `stage: preflight` (which raises its revision) and refuses with exit 4, naming the changes (`stale: [...]`) and telling the Agent to render the Prompt again.
- **History of that move**: a new task operation `stale`, class `lifecycle`, transition `[open → draft]`, the changes as its message.
- **`update`** of a precondition field moves an `open` or `awaiting-approval` Task that has a Preflight to `draft` with `stage: preflight` in the same write, its `update` line carrying the transition; a `draft` Task stays as it is; `in-progress`, `in-review` and `done` stay untouched, and so does a Task with `preflight: none`. **`group update`** does the same for each member it re-renders, in the write of its raise (`raise`/`raiseOnce` in `Planning.java`).
- **`--format md`** of `next`, `start` and `show` lists the changes and the Pin.

Tests: CLI tests through CliHarness in a scratch Workspace with a doc and a roadmap store, next to `PreflightCliTest`: `finish` of a Preflight writes the Pin in both endings, with the Documents and tickets a glob matches and without plain files and Tasks; `update`/`refine` refuse the field; the Task's own content change makes the Pin stale, a relabel and an `approve` do not; a content change of an input Document (`revise`) does, a `submit`/`approve` of it does not; a `ticket update` or `ticket resolve` of a matched ticket does, a `claim` and a `log` do not; a ticket with an old unmarked History entry since the Pin counts as changed; a new and a vanished glob match do; `next` moves a stale Task to `draft`, hands it out as a Preflight and reports `stale`; `start` on a stale Task moves it and refuses with exit 4; an open Task with a Preflight and no Pin goes to `draft` on `next`; `update` and `group update` move an `open` and an `awaiting-approval` Task to `draft`, not a `draft`, `in-progress` or `preflight: none` Task; the `stale` History line.

## History

- 2026-12-01T15:44:10.059580600Z r1 agent:meta — created
- 2026-12-02T12:06:09.054639600Z r2 agent:meta — updated inputs
- 2026-12-02T14:19:40.468256300Z r3 agent:meta update content {inputs} — updated
- 2026-12-02T14:58:18.038984300Z r4 agent:meta update content {description, inputs, outputs} — updated
- 2026-12-02T15:10:23.298116300Z r5 agent:coder [open → in-progress] start lifecycle — started
- 2026-12-02T15:10:30.163262000Z agent:coder log lifecycle — Read the inputs and code; wrote PreflightPins, the Tickets port (at-roadmap ticket show), the Pin in finishPreflight, the stale check in next and start, and the moves to draft in update and group update
- 2026-12-02T15:14:08.637211700Z agent:coder log lifecycle — Added preflight-pin to types/task.schema.json and the contract; PreflightPinCliTest (19 cases) green
- 2026-12-02T15:21:59.762026900Z r6 agent:coder [in-progress → in-review] finish lifecycle — finished: Built the Preflight Pin: finish of a Preflight writes preflight-pin, next and start send a stale open Task to draft (operation stale), update and group update move open and awaiting-approval Tasks with a Preflight to draft; reviewers: PreflightPins, the new Tickets port, start writing before its exit 4, and preflight-pin added to the task store policy's Tool fields; waiting for review
- 2026-12-02T15:24:23.509337600Z r7 human:tsbo [in-review → done] review submit lifecycle — approved in REVIEW-0071
