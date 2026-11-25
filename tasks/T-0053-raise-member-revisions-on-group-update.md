---
id: T-01M86XGETFSVHQ6PF91XTGXYZX
handle: T-0053
type: task
title: Raise member revisions on group update
status: open
revision: 3
created: 2026-11-24T13:56:44.514263500Z
updated: 2026-11-25T09:26:17.519805100Z
author: agent:meta
refs:
  - id: T-01M841PEEBKY3TWK0J8TB8SQZK
    rel: depends-on
    handle: T-0037
group: p2b
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md
  - name: detail
    glob: architecture/roadmap/tickets/089-detailing-group-update-revisions.md
  - name: groups
    glob: architecture/roadmap/tickets/024-managing-groups.md
  - name: templated
    glob: architecture/roadmap/tickets/011-templated-task-definitions.md
  - name: group-descriptions
    glob: architecture/roadmap/tickets/074-group-descriptions-as-templates.md
  - name: errors
    glob: architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md
  - name: phase
    glob: architecture/roadmap/phase-2b-roadmap.md
rework: 0
attempts: 0
blockers: []
order: 37.875
outputs:
  - path: tools/task/src/main/resources/openapi.yaml
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Planning.java
  - path: tools/task/src/test/java/com/gft/tsbo/agenttools/task/GroupsCliTest.java
---
Build item 11 of [Pinning what a ref was read at](architecture/roadmap/tickets/083-pinning-what-a-ref-was-read-at.md) (input `decision`) in `at-task`, as [Detailing group update revisions](architecture/roadmap/tickets/089-detailing-group-update-revisions.md) details it (input `detail`; its items are the rules where they amend 083, [Templated Task definitions](architecture/roadmap/tickets/011-templated-task-definitions.md) (input `templated`) and [Managing Groups](architecture/roadmap/tickets/024-managing-groups.md) (input `groups`)): `group update` raises the revision of every member Task whose rendered definition changes, with a History entry naming the Group.

Scope:

- Render every member of the Group in memory against the Group before and after the update and compare everything `RenderTask` produces: `vars`, the rendered fields and the body (089 item 1). A change of the Group's description alone raises nobody (item 2). Members of every status count (item 3).
- Refuse with exit 2 when a member that renders before would fail after; members already unrenderable do not block, but a changed error message or failed -> ok counts as a change (item 4). The problem names all such members and carries `unrenderable: [{handle, error}]`; nothing is written (item 5). Errors are problems on stderr in every format, as [Errors as JSON, reports in the requested format](architecture/roadmap/tickets/087-errors-as-json-reports-in-the-requested-format.md) (input `errors`) decides.
- All checks before the first write; then each changed member, re-read for its current revision, then the Group last with its revision check; a member moved in between is retried once; any other failure aborts, naming the members already raised (item 6). The invariant: a Task's rendering never changes without its revision being raised.
- Each raised member gets the History line `re-rendered by group update G-...` with the update's author, its `rN` marker, no `from -> to`, no `run` (item 8). The Group gets no History line.
- The response gains `re-rendered: [{handle, revision}]`, in JSON and `--format text|md` (item 7).

What to build on: `group update` is `Planning.updateGroup` (task `usecase`), reached through `TaskList.updateGroup` from `TaskModule`; today it checks the `--unset` entries and the description, then writes only the Group through `context.tasks().update` with the Group's revision. `RenderTask.render(fm, body, groupEntry, inputsFn)` takes the Group `Entry` explicitly and returns `Rendered(fields, description, vars, sources)`; it throws `RenderException` on a failure. Member writes with a History line go through `TaskListContext.change` (which appends `History.append` with `rev+1`); `Redo` shows the loop over several Tasks re-reading each one's revision. The response is `ReadModel.detail` of the Group (contract `group.update` in `tools/task/src/main/resources/openapi.yaml`).

Tests, test-first, in `GroupsCliTest.Definitions` through CliHarness in a scratch Workspace (089 item 10): a var change raises only the members using it, with the History line; a member not using it keeps its revision; a `--title` change raises a member using `.group.title`; a description change raises nobody; a `done` member is raised; `--unset` of a var a member uses is exit 2 with `unrenderable` and leaves the Group and every member unchanged; a member already unrenderable does not block; `re-rendered` in JSON and `--format md`; a stale Group revision is exit 4 and raises no member.

Docs: update `architecture/README.md` and `tools/CLAUDE.md` where they describe `group update` (089 item 11); they are not outputs.

## History

- 2026-11-24T13:56:44.495479400Z agent:meta — created
- 2026-11-24T13:57:02.994321400Z agent:meta — moved after T-0052
- 2026-11-25T09:26:17.519805100Z r3 agent:meta — updated description, inputs, outputs
