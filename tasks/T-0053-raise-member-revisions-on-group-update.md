---
id: T-01M86XGETFSVHQ6PF91XTGXYZX
handle: T-0053
type: task
title: Raise member revisions on group update
status: done
revision: 10
created: 2026-11-24T13:56:44.514263500Z
updated: 2026-11-25T10:12:43.142131900Z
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
  - name: vars
    glob: architecture/roadmap/tickets/090-group-vars-raise-every-member.md
rework: 0
attempts: 0
blockers:
  - id: B1
    question: '089 contradicts itself. Item 1 compares a member''s whole render incl.
      its merged vars, and every member inherits the Group''s vars (show and the Prompt
      carry them), so any var change raises EVERY member. Item 10 expects ''a var
      change raises only the members using it''. Recommendation: keep item 1 (vars
      count, since Prompt Templates read vars.* and show lists them); change the test
      to: a var change raises every member, while a title change raises only members
      using .group.title and a description change raises nobody. Alternative: compare
      only the rendered fields and body, not vars; then only members whose fields
      or body use the var are raised, but a Prompt Template using vars.x would not
      raise.'
    raised-by: agent:coder
    raised: 2026-11-25T09:47:51.326370900Z
    answer: 'As recommended, recorded in Group vars raise every member (090): item
      1 of 089 stands, the merged vars count, so a Group var change raises every member;
      the selective test is a --title change raising only the members using .group.title.'
    resolved-by: human:tsbo
    resolved: 2026-11-25T10:03:36.993301700Z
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

Tests, test-first, in `GroupsCliTest.Definitions` through CliHarness in a scratch Workspace (089 item 10, as amended by [Group vars raise every member](architecture/roadmap/tickets/090-group-vars-raise-every-member.md), input `vars`, after the Blocker B1): a var change raises every member, with the History line; a `--title` change raises only a member using `.group.title`, a member not using it keeps its revision; a description change raises nobody; a `done` member is raised; `--unset` of a var a member uses is exit 2 with `unrenderable` and leaves the Group and every member unchanged; a member already unrenderable does not block; `re-rendered` in JSON and `--format md`; a stale Group revision is exit 4 and raises no member.

Docs: update `architecture/README.md` and `tools/CLAUDE.md` where they describe `group update` (089 item 11); they are not outputs.

## History

- 2026-11-24T13:56:44.495479400Z agent:meta — created
- 2026-11-24T13:57:02.994321400Z agent:meta — moved after T-0052
- 2026-11-25T09:26:17.519805100Z r3 agent:meta — updated description, inputs, outputs
- 2026-11-25T09:42:41.713648400Z r4 agent:coder [open → in-progress] — started
- 2026-11-25T09:47:49.436130500Z agent:coder — Tests in GroupsCliTest.Definitions and the implementation in Planning.updateGroup (render before/after, refusal, members before Group, re-rendered) and the contract written; TaskCliTest's broken-Task test now breaks the Task by hand edit. All new tests pass but one, which shows a contradiction in 089.
- 2026-11-25T09:47:51.326370900Z r5 agent:coder [in-progress → open] — blocker raised: 089 contradicts itself. Item 1 compares a member's whole render incl. its merged vars, and every member inherits the Group's vars (show and the Prompt carry them), so any var change raises EVERY member. Item 10 expects 'a var change raises only the members using it'. Recommendation: keep item 1 (vars count, since Prompt Templates read vars.* and show lists them); change the test to: a var change raises every member, while a title change raises only members using .group.title and a description change raises nobody. Alternative: compare only the rendered fields and body, not vars; then only members whose fields or body use the var are raised, but a Prompt Template using vars.x would not raise.
- 2026-11-25T10:03:36.993301700Z r6 human:tsbo — blocker B1 resolved: As recommended, recorded in Group vars raise every member (090): item 1 of 089 stands, the merged vars count, so a Group var change raises every member; the selective test is a --title change raising only the members using .group.title.
- 2026-11-25T10:03:47.994318700Z r7 agent:meta — updated description, inputs
- 2026-11-25T10:03:50.989082200Z r8 agent:coder [open → in-progress] — started
- 2026-11-25T10:10:20.333882500Z agent:coder — Tests adapted to 090 (a var change raises every member; the already-broken member stays unraised on a var change); item maps ordered {handle, ...} for the md table; mvn verify green; md output of group update and the refusal checked.
- 2026-11-25T10:10:22.979945500Z r9 agent:coder [in-progress → in-review] — finished: group update renders each member against the Group before and after, raises the changed ones (any status) with 're-rendered by group update G-…' before writing the Group, refuses making a member unrenderable (exit 2, unrenderable) and reports re-rendered; reviewers should also look at TaskCliTest.aTaskThatNoLongerRendersStopsTheLine (now breaks its Task by hand edit), ticket 090, and the abort path (retry on conflict, the error naming raised members), which no test exercises.; waiting for review
- 2026-11-25T10:12:43.142131900Z r10 human:tsbo [in-review → done] — approved in REVIEW-0044
