---
id: T-01M7WNYKKBX7WA3CWQ0CHJRHSX
handle: T-0032
type: task
title: Render Group descriptions as templates
status: done
revision: 4
created: 2026-11-20T14:32:15.230175500Z
updated: 2026-11-20T15:39:40.563778900Z
author: agent:meta
refs:
  - id: T-01M75EDED889TJS6PYN1ATKPAT
    rel: depends-on
group: p2
role: coder
template: work-on-task
review: human
inputs:
  - name: decision
    glob: architecture/roadmap/tickets/074-group-descriptions-as-templates.md
  - name: templated-tasks
    glob: architecture/roadmap/tickets/011-templated-task-definitions.md
  - name: templates
    glob: architecture/roadmap/tickets/012-sets-and-iteration.md
  - name: phase
    glob: architecture/roadmap/phase-2-specs-and-documents.md
  - name: template-adr
    id: ADR-0004
outputs:
  - path: tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/template/Functions.java
  - path: tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/ReadModel.java
  - path: tasks/G-0001-p2-spec-adr-tool-doc-store.md
rework: 0
attempts: 0
blockers: []
---
Render a Group's description as a template when `at-template render --task` builds the Prompt, add the template helper `has`, and make Group `p2`'s code rules depend on the label `no-code`, as [Group descriptions as templates](architecture/roadmap/tickets/074-group-descriptions-as-templates.md) decides. That ticket (input `decision`) is the authority; this description says where to start.

## Scope

1. **`has <value> <list>`** (074 item 2): add it to `Functions.standard()` in `tools/common/src/main/java/com/gft/tsbo/agenttools/common/domain/template/Functions.java`, beside `hasPrefix` and `contains`, with Sprig's argument order. True when the list holds an element equal to the value (as `eq` compares); a nil list is false; any other non-list is an error in the form of `join`'s ("wrong type for value; expected list; got …").
2. **Rendering the Group description** (074 item 1): `ReadModel.promptData` (`tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/ReadModel.java`) puts the Group's body into `group.description` as raw text. Render it with the shared template engine (as `RenderTask` renders a body) against the Prompt's data built in that method: `task` (with the rendered fields, so `task.labels`), `group` (key, title), `vars`, `inputs`. A render failure is a usage error (exit 2) naming "(Group <key>) description". `group show` and the Group's file stay raw; `RenderTask`'s scope stays unchanged.
3. **Parse check on Group writes** (074 item 3): `Planning.createGroup` and `updateGroup` (`tools/task/src/main/java/com/gft/tsbo/agenttools/task/usecase/Planning.java`) refuse a description that does not parse, exit 2, naming the Group. No `render`/`delims` for Groups.
4. **Group `p2`** (074 item 4), last, after `mvn verify` is green: with `dist/bin/at-task group update p2 --revision <n> --description …` put the three rules on `mvn verify`, "Work test-first … CliHarness" and "Check the `--format md` output" under the condition 074 item 4 gives verbatim, keeping every other line and the order of the list. Then render the Prompts of T-0029 (labelled `no-code`: no code rules) and of this Task (code rules shown) with `dist/bin/at-template render --task <Handle> --format text`, and quote the "Working in this Group" sections in a `log`.

## Tests

Test-first. Unit tests in `TemplatesTest` (`tools/common/src/test/java/com/gft/tsbo/agenttools/common/domain/template/`) for `has`: hit, miss, nil list, non-list error. End to end through CliHarness in a scratch Workspace: in `TemplateCliTest` (`tools/template/src/test/java/com/gft/tsbo/agenttools/template/`), next to `theBuiltInTemplateCarriesTheGroupsDescriptionAndHowToStartAndAsk`, a Group description with the condition renders its text for a Task without the label, omits it for a Task with it, works for a Task without any `labels`, sees `vars.*`, and a description that fails to render gives exit 2 naming the Group; in `GroupsCliTest` (`tools/task/src/test/java/com/gft/tsbo/agenttools/task/`), `group create` and `group update` with an unparsable description give exit 2 and write nothing, and `group show` prints the raw text.

Check the `--format md` output of `at-template render --task` and `at-task group show`. The finish summary names the files changed beyond the outputs (e.g. `Planning.java`, the tests).

## History

- 2026-11-20T14:32:15.200334400Z agent:meta — created
- 2026-11-20T14:38:21.959761100Z agent:coder [open → in-progress] — started
- 2026-11-20T14:38:23.048918000Z agent:coder — Branch p2/group-templates off main; mvn verify green before starting. Wrote failing tests first: TemplatesTest.Has (hit, miss, nil list, non-list error), GroupsCliTest parse check on group create/update and raw group show.
- 2026-11-20T14:42:58.496317300Z agent:coder — Implemented: has in Functions.standard() (nil list false, non-list error as join's); ReadModel.promptData renders the Group description against task/group/vars/inputs, exit 2 naming '(Group <key>) description', task.labels defaults to an empty list so the condition works without labels; Planning.createGroup/updateGroup refuse an unparsable description (exit 2, naming the Group, nothing written). Tests in TemplatesTest, TemplateCliTest, GroupsCliTest green; mvn verify exit 0.
- 2026-11-20T14:43:41.581533600Z agent:coder — Group p2 updated (revision 5): the mvn verify sentence of the first rule, the test-first/CliHarness rule and the --format md rule now stand under { { if not (has "no-code" .task.labels) }}; every other line and the order kept. Rendered 'Working in this Group' sections:  --- T-0029 Manage specs, ADRs and all other Documents in the Workspace; validate Document Types and links. See architecture/roadmap/phase-2-specs-and-documents.md and the tickets it links.  How to work on a Task of this Group:  - Read CLAUDE.md and tools/CLAUDE.md first. - Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc and at-spec call; the role is in the frontmatter of the Task's file. - Work on a branch `p2/<short-name>` off the current main. - Name in the finish summary what a reviewer should look at beyond the Task's outputs. - After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.  --- T-0032 Manage specs, ADRs and all other Documents in the Workspace; validate Document Types and links. See architecture/roadmap/phase-2-specs-and-documents.md and the tickets it links.  How to work on a Task of this Group:  - Read CLAUDE.md and tools/CLAUDE.md first. Build and test with `mvn verify` through the Bash tool (see "Environment gotchas (Windows)" in CLAUDE.md); it is green before you start and when you finish. - Set AGENT_TOOLS_COMMON_AUTHOR=agent:<role> for every at-task, at-doc and at-spec call; the role is in the frontmatter of the Task's file. - Work on a branch `p2/<short-name>` off the current main. - Work test-first. Test CLI behaviour end to end through CliHarness in a scratch Workspace; tests never touch the repo's own docs/ or tasks/. - Check the `--format md` output of every new or changed command. - Name in the finish summary what a reviewer should look at beyond the Task's outputs. - After finish, stop: commit and open the PR only when the human has reviewed the Task and asks for it.
- 2026-11-20T14:43:54.941903100Z agent:coder [in-progress → in-review] — finished: Group descriptions now render as templates in the Prompt (has helper, parse check on group create/update, Group p2's code rules under the no-code condition); beyond the outputs review Planning.java (parse check runs before the default Group is created), the task.labels empty-list default in ReadModel.promptData, has treating elements of another kind as unequal instead of eq's error, the mvn verify sentence kept inline in the first rule, and the tests in TemplatesTest, TemplateCliTest and GroupsCliTest.; waiting for review
- 2026-11-20T15:39:40.563778900Z human:tsbo [in-review → done] — approved in REVIEW-0034
